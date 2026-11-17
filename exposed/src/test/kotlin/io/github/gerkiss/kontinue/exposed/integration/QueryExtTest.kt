package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.DuplicateSortPolicy
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.UnlimitedPageSizePolicy
import io.github.gerkiss.kontinue.core.UnsupportedSortFieldPolicy
import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.cursor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.rawRequest
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.SqlLogger
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.core.statements.StatementContext
import org.jetbrains.exposed.v1.core.statements.expandArgs
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private object QueryBooks : Table("query_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val score = double("score").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
        field(score)
    }
}

private object QueryAuthors : Table("query_authors"), SortableTable {
    val id = integer("id")
    val name = varchar("name", 255)
    val bookId = integer("book_id") references QueryBooks.id

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(name)
    }
}

class QueryExtTest {

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(QueryBooks, QueryAuthors)

            QueryBooks.insert {
                it[id] = 1
                it[title] = "Alpha"
                it[score] = 9.0
            }
            QueryBooks.insert {
                it[id] = 2
                it[title] = "Bravo"
                it[score] = 7.0
            }
            QueryBooks.insert {
                it[id] = 3
                it[title] = "Charlie"
                it[score] = null
            }
            QueryBooks.insert {
                it[id] = 4
                it[title] = "Delta"
                it[score] = 8.0
            }
            QueryBooks.insert {
                it[id] = 5
                it[title] = "Echo"
                it[score] = null
            }

            QueryAuthors.insert {
                it[id] = 1
                it[name] = "AuthorA"
                it[bookId] = 1
            }
            QueryAuthors.insert {
                it[id] = 2
                it[name] = "AuthorB"
                it[bookId] = 2
            }
            QueryAuthors.insert {
                it[id] = 3
                it[name] = "AuthorC"
                it[bookId] = 3
            }
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext {
            SchemaUtils.drop(QueryAuthors, QueryBooks)
        }
    }

    // region page size bounds

    @Test
    fun `given page size 0, when paginated, then all rows returned and nextCursor is null`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ALLOW
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "0", sorts = listOf("id,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        assertEquals(5, page.items.size)
        assertNull(page.nextCursor)
    }

    @Test
    fun `given page size 0 with cursor, when paginated, then remaining rows are returned and nextCursor is null`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ALLOW
        }
        val pagination = Pagination(config)
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstRequest = pagination.normalizeRequest(rawRequest)
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(rawRequest.copy(pageSize = "0", cursor = firstPage.nextCursor))
        val secondPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, secondRequest) }
        val ids = secondPage.items.map { it[QueryBooks.id] }

        assertEquals(3, ids.size)
        assertEquals(3, ids[0])
        assertEquals(4, ids[1])
        assertEquals(5, ids[2])
        assertNull(secondPage.nextCursor)
    }

    @Test
    fun `given the largest page size the configuration allows, when paginated, then all rows are returned`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            maxPageSize = Int.MAX_VALUE - 1
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "${Int.MAX_VALUE - 1}", sorts = listOf("id,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        assertEquals(5, page.items.size)
        assertNull(page.nextCursor)
    }

    // endregion

    // region first page

    @Test
    fun `given page size smaller than total rows, when first page fetched, then correct items are returned`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "2", sorts = listOf("id,desc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        val ids = page.items.map { it[QueryBooks.id] }

        assertEquals(2, ids.size)
        assertEquals(5, ids[0])
        assertEquals(4, ids[1])
    }

    @Test
    fun `given page size equal to total rows, when first page fetched, then nextCursor is null`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("id,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        assertNull(page.nextCursor)
        assertEquals(5, page.items.size)
    }

    @Test
    fun `given page size smaller than total rows, when first page fetched, then nextCursor is not null`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        var capturedCursor: SortCursor? = null
        val serializer = sortCursorSerializerStub {
            onSerialize = {
                capturedCursor = it
                "token"
            }
        }
        val pagination = Pagination(config, cursorSerializer = serializer)
        val request = pagination.request(pageSize = "2", sorts = listOf("id,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val expected = cursor(
            anchor("query_books.id", SortDirection.ASC, value = "2"),
            version = config.cursorVersion
        )
        assertEquals(expected, capturedCursor)
        assertEquals("token", page.nextCursor)
    }

    // endregion

    // region cursor-based next page

    @Test
    fun `given cursor from first page, when next page fetched, then returns continuation`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstRequest = pagination.normalizeRequest(rawRequest)
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        val secondPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, secondRequest) }
        val ids = secondPage.items.map { it[QueryBooks.id] }

        assertEquals(2, ids.size)
        assertEquals(3, ids[0])
        assertEquals(4, ids[1])
    }

    @Test
    fun `given cursor from second page, when last page fetched, then nextCursor is null`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstRequest = pagination.normalizeRequest(rawRequest)
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        val secondPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, secondRequest) }
        assertNotNull(secondPage.nextCursor)

        val thirdRequest = pagination.normalizeRequest(rawRequest.copy(cursor = secondPage.nextCursor))
        val thirdPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, thirdRequest) }
        val ids = thirdPage.items.map { it[QueryBooks.id] }

        assertEquals(1, ids.size)
        assertEquals(5, ids[0])
        assertNull(thirdPage.nextCursor)
    }

    /**
     * The version travels in the token itself, so a deployment that has moved on rejects the pages
     * it handed out earlier instead of continuing them under rules that changed underneath.
     */
    @Test
    fun `given cursor issued under an earlier cursor version, when read back by a newer config, then InvalidCursorException is thrown`() {
        val issuingConfig = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            cursorVersion = 1
        }
        val issuing = Pagination(issuingConfig)
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstPage = withDatabaseContext {
            QueryBooks.selectAll().paginated(issuing, issuing.normalizeRequest(rawRequest))
        }
        assertNotNull(firstPage.nextCursor)

        val readingConfig = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            cursorVersion = 2
        }
        val reading = Pagination(readingConfig)

        val exception = assertFailsWith<InvalidCursorException> {
            reading.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "1")
        assertContains(message, "2")
    }

    // endregion

    // region nullable column sorting

    @Test
    fun `given a nullable sort field and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("score,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }

        assertContains(exception.message.orEmpty(), "score")
    }

    @Test
    fun `given nullable score column with NULLS_LAST, when sorted by score asc, then non-null rows come first`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("score,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        val scores = page.items.map { it[QueryBooks.score] }

        assertEquals(7.0, scores[0])
        assertEquals(8.0, scores[1])
        assertEquals(9.0, scores[2])
        assertEquals(null, scores[3])
        assertEquals(null, scores[4])
    }

    @Test
    fun `given nullable score column with NULLS_FIRST, when sorted by score asc, then null rows come first`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("score,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        val scores = page.items.map { it[QueryBooks.score] }

        assertEquals(null, scores[0])
        assertEquals(null, scores[1])
        assertEquals(7.0, scores[2])
        assertEquals(8.0, scores[3])
        assertEquals(9.0, scores[4])
    }

    @Test
    fun `given NULLS_LAST and tie-breaker ASC, when sorted by score asc, then null rows are ordered by id asc`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("score"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        val ids = page.items.map { it[QueryBooks.id] }

        assertEquals(2, ids[0]) // score=7.0
        assertEquals(4, ids[1]) // score=8.0
        assertEquals(1, ids[2]) // score=9.0
        assertEquals(3, ids[3]) // null, id=3
        assertEquals(5, ids[4]) // null, id=5
    }

    @Test
    fun `given NULLS_LAST and tie-breaker DESC, when sorted by score asc, then null rows are ordered by id desc`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.DESC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("score,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        val ids = page.items.map { it[QueryBooks.id] }

        assertEquals(2, ids[0]) // score=7.0
        assertEquals(4, ids[1]) // score=8.0
        assertEquals(1, ids[2]) // score=9.0
        assertEquals(5, ids[3]) // null, id=5
        assertEquals(3, ids[4]) // null, id=3
    }

    @Test
    fun `given NULLS_FIRST and tie-breaker ASC, when sorted by score asc, then null rows are ordered by id asc`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("score"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        val ids = page.items.map { it[QueryBooks.id] }

        assertEquals(3, ids[0]) // null, id=3
        assertEquals(5, ids[1]) // null, id=5
        assertEquals(2, ids[2]) // score=7.0
        assertEquals(4, ids[3]) // score=8.0
        assertEquals(1, ids[4]) // score=9.0
    }

    @Test
    fun `given NULLS_FIRST and tie-breaker DESC, when sorted by score asc, then null rows are ordered by id desc`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.DESC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("score,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        val ids = page.items.map { it[QueryBooks.id] }

        assertEquals(5, ids[0]) // null, id=5
        assertEquals(3, ids[1]) // null, id=3
        assertEquals(2, ids[2]) // score=7.0
        assertEquals(4, ids[3]) // score=8.0
        assertEquals(1, ids[4]) // score=9.0
    }

    // endregion

    // region cursor on nullable column

    @Test
    fun `given cursor after sort on nullable column, when next page fetched, then continuation is correct`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val rawRequest = rawRequest(pageSize = "3", sorts = listOf("score,desc"))
        val firstRequest = pagination.normalizeRequest(rawRequest)
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        val secondPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, secondRequest) }
        val ids = secondPage.items.map { it[QueryBooks.id] }

        assertEquals(2, ids.size)
        assertEquals(3, ids[0])
        assertEquals(5, ids[1])
        assertNull(secondPage.nextCursor)
    }

    /**
     * Paging a nullable column asks the null flag to do two different jobs at once: place the null
     * rows in the ORDER BY, and decide in the WHERE clause which side of the pivot a row falls on.
     * The four combinations below are what keep those two in agreement, because a disagreement
     * would not fail loudly — it would quietly skip or repeat the rows around the null boundary.
     *
     * The books hold score 9.0, 7.0, null, 8.0, null for ids 1 to 5, and the tie-breaker is id
     * ascending, so the two null rows are ordered 3 then 5 wherever they land.
     */
    @Test
    fun `given NULLS_LAST and score ascending, when paged through, then non-null rows come first and every row is visited once`() {
        val ids = pageThroughIds(NullSortOrder.NULLS_LAST, "score,asc")

        assertEquals(listOf(2, 4, 1, 3, 5), ids)
    }

    @Test
    fun `given NULLS_LAST and score descending, when paged through, then non-null rows come first and every row is visited once`() {
        val ids = pageThroughIds(NullSortOrder.NULLS_LAST, "score,desc")

        assertEquals(listOf(1, 4, 2, 3, 5), ids)
    }

    @Test
    fun `given NULLS_FIRST and score ascending, when paged through, then null rows come first and every row is visited once`() {
        val ids = pageThroughIds(NullSortOrder.NULLS_FIRST, "score,asc")

        assertEquals(listOf(3, 5, 2, 4, 1), ids)
    }

    @Test
    fun `given NULLS_FIRST and score descending, when paged through, then null rows come first and every row is visited once`() {
        val ids = pageThroughIds(NullSortOrder.NULLS_FIRST, "score,desc")

        assertEquals(listOf(3, 5, 1, 4, 2), ids)
    }

    // endregion

    // region page metadata

    @Test
    fun `given known sort field, when paginated, then field is in appliedSorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("title,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val appliedFields = page.metadata.appliedSorts.map { it.field }
        assertContains(appliedFields, "query_books.title")
    }

    @Test
    fun `given unknown sort field and the IGNORE policy, when paginated, then field is in ignoredSorts`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("unknown,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val ignoredFields = page.metadata.ignoredSorts.map { it.field }
        assertContains(ignoredFields, "unknown")
    }

    @Test
    fun `given unknown sort field and the IGNORE policy, when paging with the returned cursor, then the next page continues`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE
        }
        val pagination = Pagination(config)
        val sorts = listOf("unknown,asc", "title,asc")
        val firstRequest = pagination.request(pageSize = "2", sorts = sorts)
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.request(pageSize = "2", cursor = firstPage.nextCursor, sorts = sorts)
        val secondPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, secondRequest) }

        val firstTitles = firstPage.items.map { it[QueryBooks.title] }
        val secondTitles = secondPage.items.map { it[QueryBooks.title] }
        assertEquals(listOf("Alpha", "Bravo"), firstTitles)
        assertEquals(listOf("Charlie", "Delta"), secondTitles)
    }

    @Test
    fun `given unknown sort field and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("unknown,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }

        assertContains(exception.message.orEmpty(), "unknown")
    }

    /**
     * The tie-breaker truncates whatever follows it, so an unknown field placed after it would
     * escape the policy if the two ran in the other order.
     */
    @Test
    fun `given unknown sort field after the tie-breaker and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("id,asc", "unknown,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }

        assertContains(exception.message.orEmpty(), "unknown")
    }

    @Test
    fun `given no sorts requested, when paginated, then tie-breaker is in addedSorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = emptyList())

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val addedFields = page.metadata.addedSorts.map { it.field }
        assertContains(addedFields, "query_books.id")
    }

    @Test
    fun `given sort field after tie-breaker, when paginated, then trailing field is in removedSorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("id,asc", "title,asc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val removedFields = page.metadata.removedSorts.map { it.field }
        assertContains(removedFields, "query_books.title")
    }

    /**
     * The duplicate policy reads names that a registry has already resolved, so it cannot be
     * escaped by spelling one of the two occurrences differently.
     */
    @Test
    fun `given the same field sorted twice under different spellings and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            duplicateSortPolicy = DuplicateSortPolicy.ERROR
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("title,asc", "query_books.title,desc"))

        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }

        val message = exception.message.orEmpty()
        assertContains(message, "query_books.title")
        assertContains(message, "duplicateSortPolicy")
    }

    @Test
    fun `given a duplicate sort and the FIRST_WINS policy, when paginated, then the dropped sort is in duplicateSorts`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS
        }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("title,asc", "title,desc"))

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val duplicates = page.metadata.duplicateSorts.map { it.field to it.direction }
        assertEquals(listOf("query_books.title" to SortDirection.DESC), duplicates)
    }

    // endregion

    // region join

    @Test
    fun `given join between QueryBooks and QueryAuthors, when paginated by author name desc, then correct rows returned`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("query_authors.name,desc"))

        val page = withDatabaseContext {
            QueryBooks.join(QueryAuthors, JoinType.LEFT, onColumn = QueryBooks.id, otherColumn = QueryAuthors.bookId)
                .selectAll()
                .paginated(pagination, listOf(QueryBooks, QueryAuthors), request)
        }
        val ids = page.items.map { it[QueryBooks.id] }

        assertEquals(5, ids.size)
        assertEquals(3, ids[0]) // AuthorC
        assertEquals(2, ids[1]) // AuthorB
        assertEquals(1, ids[2]) // AuthorA
        assertEquals(4, ids[3]) // null name, id=4
        assertEquals(5, ids[4]) // null name, id=5
    }

    // endregion

    // region predicate mode

    @Test
    fun `given a cursor and the FAST predicate mode, when the next page is fetched, then the query is bounded on the first sort field`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            predicateMode = PredicateMode.FAST
        }

        val sql = nextPageSql(config)

        assertContains(sql, ">= 'Bravo'")
    }

    @Test
    fun `given a cursor and the NORMAL predicate mode, when the next page is fetched, then the query is not bounded on the first sort field`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            predicateMode = PredicateMode.NORMAL
        }

        val sql = nextPageSql(config)

        assertFalse(sql.contains(">="))
    }

    // endregion

    // region explicit registries

    /**
     * The registry exposes the column under a name the table's own registry does not know, so the
     * page can only come back if the given registries are what resolved the sort.
     */
    @Test
    fun `given registries passed instead of tables, when paginated, then they resolve the requested sorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val registry = QueryBooks.sortFieldRegistry {
            field(QueryBooks.title, name = "caption")
            tieBreaker(QueryBooks.id)
        }
        val request = pagination.request(pageSize = "2", sorts = listOf("caption,desc"))

        val page = withDatabaseContext {
            QueryBooks.selectAll().paginated(pagination, listOf(registry), request)
        }
        val titles = page.items.map { it[QueryBooks.title] }

        assertEquals(listOf("Echo", "Delta"), titles)
    }

    // endregion

    /** The SQL of the page after the first one, with the cursor's values written in, under [config]. */
    private fun nextPageSql(config: PaginationConfig): String {
        val pagination = Pagination(config)
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("title,asc"))
        val firstPage = withDatabaseContext {
            QueryBooks.selectAll().paginated(pagination, pagination.normalizeRequest(rawRequest))
        }
        val nextRequest = pagination.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        val statements = mutableListOf<String>()

        withDatabaseContext {
            TransactionManager.current().addLogger(object : SqlLogger {
                override fun log(context: StatementContext, transaction: Transaction) {
                    statements += context.expandArgs(transaction)
                }
            })
            QueryBooks.selectAll().paginated(pagination, nextRequest)
        }

        return statements.single()
    }

    /** Pages under [nullOrder], in pages short enough that a cursor has to cross the null boundary. */
    private fun pageThroughIds(nullOrder: NullSortOrder, sort: String): List<Int> {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = nullOrder
        }
        val pagination = Pagination(config)

        return pageThrough(
            pagination,
            query = { QueryBooks.selectAll() },
            pageSize = 2,
            sorts = listOf(sort)
        ) { it[QueryBooks.id] }
    }
}
