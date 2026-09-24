package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import kotlin.test.*
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll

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

            QueryBooks.insert { it[id] = 1; it[title] = "Alpha"; it[score] = 9.0 }
            QueryBooks.insert { it[id] = 2; it[title] = "Bravo"; it[score] = 7.0 }
            QueryBooks.insert { it[id] = 3; it[title] = "Charlie"; it[score] = null }
            QueryBooks.insert { it[id] = 4; it[title] = "Delta"; it[score] = 8.0 }
            QueryBooks.insert { it[id] = 5; it[title] = "Echo"; it[score] = null }

            QueryAuthors.insert { it[id] = 1; it[name] = "AuthorA"; it[bookId] = 1 }
            QueryAuthors.insert { it[id] = 2; it[name] = "AuthorB"; it[bookId] = 2 }
            QueryAuthors.insert { it[id] = 3; it[name] = "AuthorC"; it[bookId] = 3 }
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
        val rawRequest = RawPageRequest(pageSize = "0", cursor = null, sorts = listOf("id,asc"))
        val request = pagination.normalizeRequest(rawRequest)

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
        val rawRequest = RawPageRequest(pageSize = "2", cursor = null, sorts = listOf("id,asc"))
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
        val rawRequest = RawPageRequest(pageSize = "${Int.MAX_VALUE - 1}", cursor = null, sorts = listOf("id,asc"))
        val request = pagination.normalizeRequest(rawRequest)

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
        val rawRequest = RawPageRequest(pageSize = "2", cursor = null, sorts = listOf("id,desc"))
        val request = pagination.normalizeRequest(rawRequest)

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
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("id,asc"))
        val request = pagination.normalizeRequest(rawRequest)

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        assertNull(page.nextCursor)
        assertEquals(5, page.items.size)
    }

    @Test
    fun `given page size smaller than total rows, when first page fetched, then nextCursor is not null`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        var capturedCursor: SortCursor? = null
        val serializer = sortCursorSerializerStub { onSerialize = { capturedCursor = it; "token" } }
        val pagination = Pagination(config, cursorSerializer = serializer)
        val rawRequest = RawPageRequest(pageSize = "2", cursor = null, sorts = listOf("id,asc"))
        val request = pagination.normalizeRequest(rawRequest)

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val expected = SortCursor(
            anchors = listOf(
                SortCursorAnchor(field = "query_books.id", direction = SortDirection.ASC, value = "2")
            )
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
        val rawRequest = RawPageRequest(pageSize = "2", cursor = null, sorts = listOf("id,asc"))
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
        val rawRequest = RawPageRequest(pageSize = "2", cursor = null, sorts = listOf("id,asc"))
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
    fun `given cursor issued under an earlier cursor version, when read back by a newer config, then throws`() {
        val issuing = Pagination(paginationConfig { defaultSortDirection = SortDirection.ASC; cursorVersion = 1 })
        val rawRequest = RawPageRequest(pageSize = "2", cursor = null, sorts = listOf("id,asc"))
        val firstPage = withDatabaseContext {
            QueryBooks.selectAll().paginated(issuing, issuing.normalizeRequest(rawRequest))
        }
        assertNotNull(firstPage.nextCursor)

        val reading = Pagination(paginationConfig { defaultSortDirection = SortDirection.ASC; cursorVersion = 2 })

        val exception = assertFailsWith<InvalidCursorException> {
            reading.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        }

        assertEquals("Cursor version 1 is no longer supported, expected 2", exception.message)
    }

    // endregion

    // region nullable column sorting

    @Test
    fun `given a nullable sort field and the ERROR policy, when paginated, then InvalidSortException names the field`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR
        }
        val pagination = Pagination(config)
        val request = pagination.normalizeRequest(
            RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("score,asc"))
        )

        val failure = assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }

        assertContains(failure.message.orEmpty(), "score")
    }

    @Test
    fun `given nullable score column with NULLS_LAST, when sorted by score asc, then non-null rows come first`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("score,asc"))
        val request = pagination.normalizeRequest(rawRequest)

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
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("score,asc"))
        val request = pagination.normalizeRequest(rawRequest)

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
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("score"))
        val request = pagination.normalizeRequest(rawRequest)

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
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("score,asc"))
        val request = pagination.normalizeRequest(rawRequest)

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
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("score"))
        val request = pagination.normalizeRequest(rawRequest)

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
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("score,asc"))
        val request = pagination.normalizeRequest(rawRequest)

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
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "3", cursor = null, sorts = listOf("score,desc"))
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
        assertEquals(listOf(2, 4, 1, 3, 5), pageThroughIds(NullSortOrder.NULLS_LAST, "score,asc"))
    }

    @Test
    fun `given NULLS_LAST and score descending, when paged through, then non-null rows come first and every row is visited once`() {
        assertEquals(listOf(1, 4, 2, 3, 5), pageThroughIds(NullSortOrder.NULLS_LAST, "score,desc"))
    }

    @Test
    fun `given NULLS_FIRST and score ascending, when paged through, then null rows come first and every row is visited once`() {
        assertEquals(listOf(3, 5, 2, 4, 1), pageThroughIds(NullSortOrder.NULLS_FIRST, "score,asc"))
    }

    @Test
    fun `given NULLS_FIRST and score descending, when paged through, then null rows come first and every row is visited once`() {
        assertEquals(listOf(3, 5, 1, 4, 2), pageThroughIds(NullSortOrder.NULLS_FIRST, "score,desc"))
    }

    // endregion

    // region page metadata

    @Test
    fun `given known sort field, when paginated, then field is in appliedSorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("title,asc"))
        val request = pagination.normalizeRequest(rawRequest)

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val appliedFields = page.metadata.appliedSorts.map { it.field }
        assertTrue(appliedFields.contains("query_books.title"))
    }

    @Test
    fun `given unknown sort field and the IGNORE policy, when paginated, then field is in ignoredSorts`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("unknown,asc"))
        val request = pagination.normalizeRequest(rawRequest)

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val ignoredFields = page.metadata.ignoredSorts.map { it.field }
        assertTrue(ignoredFields.contains("unknown"))
    }

    @Test
    fun `given unknown sort field and the IGNORE policy, when paging with the returned cursor, then the next page continues`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE
        }
        val pagination = Pagination(config)
        val sorts = listOf("unknown,asc", "title,asc")
        val firstRequest = pagination.normalizeRequest(RawPageRequest(pageSize = "2", cursor = null, sorts = sorts))
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(
            RawPageRequest(pageSize = "2", cursor = firstPage.nextCursor, sorts = sorts)
        )
        val secondPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, secondRequest) }

        assertEquals(listOf("Alpha", "Bravo"), firstPage.items.map { it[QueryBooks.title] })
        assertEquals(listOf("Charlie", "Delta"), secondPage.items.map { it[QueryBooks.title] })
    }

    @Test
    fun `given unknown sort field and the ERROR policy, when paginated, then InvalidSortException names the field`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR
        }
        val pagination = Pagination(config)
        val request = pagination.normalizeRequest(
            RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("unknown,asc"))
        )

        val failure = assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }

        assertContains(failure.message.orEmpty(), "unknown")
    }

    /**
     * The tie-breaker truncates whatever follows it, so an unknown field placed after it would
     * escape the policy if the two ran in the other order.
     */
    @Test
    fun `given unknown sort field after the tie-breaker and the ERROR policy, when paginated, then it is still rejected`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR
        }
        val pagination = Pagination(config)
        val request = pagination.normalizeRequest(
            RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("id,asc", "unknown,asc"))
        )

        assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }
    }

    @Test
    fun `given no sorts requested, when paginated, then tie-breaker is in addedSorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = emptyList())
        val request = pagination.normalizeRequest(rawRequest)

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val addedFields = page.metadata.addedSorts.map { it.field }
        assertTrue(addedFields.contains("query_books.id"))
    }

    @Test
    fun `given sort field after tie-breaker, when paginated, then trailing field is in removedSorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("id,asc", "title,asc"))
        val request = pagination.normalizeRequest(rawRequest)

        val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }

        val removedFields = page.metadata.removedSorts.map { it.field }
        assertTrue(removedFields.contains("query_books.title"))
    }

    /**
     * The duplicate policy reads names that a registry has already resolved, so it cannot be
     * escaped by spelling one of the two occurrences differently.
     */
    @Test
    fun `given the same field sorted twice under different spellings and the ERROR policy, when paginated, then throws`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            duplicateSortPolicy = DuplicateSortPolicy.ERROR
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("title,asc", "query_books.title,desc"))
        val request = pagination.normalizeRequest(rawRequest)

        assertFailsWith<InvalidSortException> {
            withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
        }
    }

    @Test
    fun `given a duplicate sort and the FIRST_WINS policy, when paginated, then the dropped sort is in duplicateSorts`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS
        }
        val pagination = Pagination(config)
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("title,asc", "title,desc"))
        val request = pagination.normalizeRequest(rawRequest)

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
        val rawRequest = RawPageRequest(pageSize = "5", cursor = null, sorts = listOf("query_authors.name,desc"))
        val request = pagination.normalizeRequest(rawRequest)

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

    /** Walks every page two rows at a time, so the null boundary is crossed by a cursor. */
    private fun pageThroughIds(nullOrder: NullSortOrder, sort: String, pageSize: Int = 2): List<Int> {
        val pagination = Pagination(
            paginationConfig {
                defaultSortDirection = SortDirection.ASC
                nullSortOrder = nullOrder
            }
        )
        val ids = mutableListOf<Int>()
        var cursor: String? = null

        do {
            val request = pagination.normalizeRequest(
                RawPageRequest(pageSize = pageSize.toString(), cursor = cursor, sorts = listOf(sort))
            )
            val page = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, request) }
            ids += page.items.map { it[QueryBooks.id] }
            cursor = page.nextCursor
        } while (cursor != null)

        return ids
    }
}
