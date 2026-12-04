package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.helpers.withSqliteContext
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private object ComboAuthors : Table("combo_authors"), SortableTable {
    val id = integer("id")
    val name = varchar("name", 50)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(name)
    }
}

private object ComboBooks : Table("combo_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 50)
    val authorId = (integer("author_id") references ComboAuthors.id).nullable()
    val prequelId = integer("prequel_id").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
    }
}

private object ComboReviews : Table("combo_reviews"), SortableTable {
    val id = integer("id")
    val bookId = integer("book_id") references ComboBooks.id
    val rating = integer("rating")

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(rating)
    }
}

private val Sequels = ComboBooks.alias("sequels")

/**
 * Paging over joins, self-joins, grouping and subqueries combined in one query, end to end.
 *
 * Ann wrote Alpha and Charlie, Bob wrote Delta, Cid wrote nothing, and Bravo and Echo have no
 * author. Bravo and Charlie are sequels of Alpha, Echo is the sequel of Delta. Alpha has two reviews,
 * Charlie and Delta one each, Bravo and Echo none. So every outer join leaves null rows on its
 * optional side, and the self-join and the reviews fan a book out to several rows. Pages hold one
 * row, so every row but the last becomes the cursor of the next page. H2 has no FULL join, so that
 * test runs on SQLite.
 */
class JoinCombinationPagingTest {

    @BeforeTest
    fun setup() {
        withDatabaseContext { createTablesWithRows() }
        withSqliteContext { createTablesWithRows() }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(ComboReviews, ComboBooks, ComboAuthors) }
        withSqliteContext { SchemaUtils.drop(ComboReviews, ComboBooks, ComboAuthors) }
    }

    // region self-join with an outer join

    @Test
    fun `given a LEFT self-join, sequel title descending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val query = { ComboBooks.join(Sequels, JoinType.LEFT, ComboBooks.id, Sequels[ComboBooks.prequelId]).selectAll() }

        val ids = pageThroughBookAndSequelIds(pagination, query, "sequels.title,desc")

        assertEquals(listOf(4 to 5, 1 to 3, 1 to 2, 5 to null, 3 to null, 2 to null), ids)
    }

    @Test
    fun `given a grouped LEFT self-join and title descending, when paged through, then every group is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = {
            ComboBooks
                .join(Sequels, JoinType.LEFT, ComboBooks.id, Sequels[ComboBooks.prequelId])
                .select(ComboBooks.id, ComboBooks.title, Sequels[ComboBooks.id].count())
                .groupBy(ComboBooks.id, ComboBooks.title)
        }

        val ids = pageThroughBookIds(pagination, query, "title,desc")

        assertEquals(listOf(5, 4, 3, 2, 1), ids)
    }

    // endregion

    // region grouped by a column of the optional side

    @Test
    fun `given a LEFT join grouped by author name, author name descending and NULLS_FIRST, when paged through, then every group is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val query = {
            ComboBooks
                .join(ComboAuthors, JoinType.LEFT, ComboBooks.authorId, ComboAuthors.id)
                .select(ComboAuthors.name, ComboBooks.id.count())
                .groupBy(ComboAuthors.name)
        }

        val names = pageThroughAuthorNames(pagination, query, "combo_authors.name,desc")

        assertEquals(listOf(null, "Bob", "Ann"), names)
    }

    @Test
    fun `given a RIGHT join grouped by author name, author name ascending and NULLS_LAST, when paged through, then every group is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val query = {
            ComboAuthors
                .join(ComboBooks, JoinType.RIGHT, ComboAuthors.id, ComboBooks.authorId)
                .select(ComboAuthors.name, ComboBooks.id.count())
                .groupBy(ComboAuthors.name)
        }

        val names = pageThroughAuthorNames(pagination, query, "combo_authors.name,asc")

        assertEquals(listOf("Ann", "Bob", null), names)
    }

    @Test
    fun `given a FULL join grouped by author name, author name ascending and NULLS_FIRST, when paged through on SQLite, then every group is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val query = {
            ComboBooks
                .join(ComboAuthors, JoinType.FULL, ComboBooks.authorId, ComboAuthors.id)
                .select(ComboAuthors.name, ComboBooks.id.count())
                .groupBy(ComboAuthors.name)
        }

        val names = pageThroughAuthorNames(pagination, query, "combo_authors.name,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(null, "Ann", "Bob", "Cid"), names)
    }

    // endregion

    // region several outer joins with grouping

    @Test
    fun `given two LEFT joins grouped by book, author name ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every group is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughBookIds(pagination, ::reviewCountsByBook, "combo_authors.name,asc")

        assertEquals(listOf(1, 3, 4, 2, 5), ids)
    }

    @Test
    fun `given two LEFT joins grouped by book, author name ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every group is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughBookIds(pagination, ::reviewCountsByBook, "combo_authors.name,asc")

        assertEquals(listOf(1, 3, 4, 2, 5), ids)
    }

    // endregion

    // region outer join that fans out

    @Test
    fun `given a LEFT join to the reviews, rating descending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val query = { ComboBooks.join(ComboReviews, JoinType.LEFT, ComboBooks.id, ComboReviews.bookId).selectAll() }

        val ids = pageThroughBookAndReviewIds(pagination, query, "combo_reviews.rating,desc")

        assertEquals(listOf(1 to 1, 3 to 3, 1 to 2, 4 to 4, 5 to null, 2 to null), ids)
    }

    // endregion

    // region subqueries

    @Test
    fun `given a query selecting from a subquery over a LEFT join, its author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val bookRows = ComboBooks
            .join(ComboAuthors, JoinType.LEFT, ComboBooks.authorId, ComboAuthors.id)
            .select(ComboBooks.id, ComboBooks.title, ComboAuthors.name)
            .alias("book_rows")
        val query = { bookRows.selectAll() }

        val ids = pageThroughBookIds(pagination, query, "book_rows.name,asc", bookId = bookRows[ComboBooks.id])

        assertEquals(listOf(1, 3, 4, 2, 5), ids)
    }

    @Test
    fun `given a query selecting from a subquery over a LEFT join and the ERROR nullable sort field policy, when paginated by author name, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val bookRows = ComboBooks
            .join(ComboAuthors, JoinType.LEFT, ComboBooks.authorId, ComboAuthors.id)
            .select(ComboBooks.id, ComboBooks.title, ComboAuthors.name)
            .alias("book_rows")
        val query = bookRows.selectAll()
        val request = pagination.request(pageSize = "1", sorts = listOf("book_rows.name,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext { query.paginated(pagination, request) }
        }

        assertContains(exception.message.orEmpty(), "book_rows.name")
    }

    @Test
    fun `given a LEFT join to a grouped subquery, a tie-breaker passed in with the book's key and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val reviewCounts = ComboReviews
            .select(ComboReviews.bookId, ComboReviews.id.count())
            .groupBy(ComboReviews.bookId)
            .alias("review_counts")
        val query = {
            ComboBooks
                .join(reviewCounts, JoinType.LEFT, ComboBooks.id, reviewCounts[ComboReviews.bookId])
                .select(ComboBooks.id, ComboBooks.title, reviewCounts[ComboReviews.bookId])
        }
        val tieBreaker = listOf(ComboBooks.id)

        val ids = pageThroughBookIds(pagination, query, "title,asc", tieBreaker = tieBreaker)

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    // endregion

    private fun reviewCountsByBook(): Query = ComboBooks
        .join(ComboAuthors, JoinType.LEFT, ComboBooks.authorId, ComboAuthors.id)
        .join(ComboReviews, JoinType.LEFT, ComboBooks.id, ComboReviews.bookId)
        .select(ComboBooks.id, ComboBooks.title, ComboAuthors.name, ComboReviews.id.count())
        .groupBy(ComboBooks.id, ComboBooks.title, ComboAuthors.name)

    private fun pageThroughBookIds(
        pagination: Pagination,
        query: () -> Query,
        vararg sorts: String,
        bookId: Column<Int> = ComboBooks.id,
        tieBreaker: List<Column<*>>? = null
    ): List<Int> = pageThrough(
        pagination,
        query = query,
        pageSize = 1,
        sorts = sorts.toList(),
        tieBreaker = tieBreaker
    ) { it[bookId] }

    private fun pageThroughBookAndSequelIds(
        pagination: Pagination,
        query: () -> Query,
        vararg sorts: String
    ): List<Pair<Int, Int?>> = pageThrough(
        pagination,
        query = query,
        pageSize = 1,
        sorts = sorts.toList()
    ) { it[ComboBooks.id] to it.getOrNull(Sequels[ComboBooks.id]) }

    private fun pageThroughBookAndReviewIds(
        pagination: Pagination,
        query: () -> Query,
        vararg sorts: String
    ): List<Pair<Int, Int?>> = pageThrough(
        pagination,
        query = query,
        pageSize = 1,
        sorts = sorts.toList()
    ) { it[ComboBooks.id] to it.getOrNull(ComboReviews.id) }

    private fun pageThroughAuthorNames(
        pagination: Pagination,
        query: () -> Query,
        vararg sorts: String,
        database: Database = TestDatabase.default
    ): List<String?> = pageThrough(
        pagination,
        query = query,
        pageSize = 1,
        sorts = sorts.toList(),
        database = database
    ) { it.getOrNull(ComboAuthors.name) }

    private fun createTablesWithRows() {
        SchemaUtils.create(ComboAuthors, ComboBooks, ComboReviews)

        insertAuthor(1, "Ann")
        insertAuthor(2, "Bob")
        insertAuthor(3, "Cid")

        insertBook(1, "Alpha", authorId = 1, prequelId = null)
        insertBook(2, "Bravo", authorId = null, prequelId = 1)
        insertBook(3, "Charlie", authorId = 1, prequelId = 1)
        insertBook(4, "Delta", authorId = 2, prequelId = null)
        insertBook(5, "Echo", authorId = null, prequelId = 4)

        insertReview(1, bookId = 1, rating = 5)
        insertReview(2, bookId = 1, rating = 3)
        insertReview(3, bookId = 3, rating = 4)
        insertReview(4, bookId = 4, rating = 2)
    }

    private fun insertAuthor(id: Int, name: String) {
        ComboAuthors.insert {
            it[ComboAuthors.id] = id
            it[ComboAuthors.name] = name
        }
    }

    private fun insertBook(id: Int, title: String, authorId: Int?, prequelId: Int?) {
        ComboBooks.insert {
            it[ComboBooks.id] = id
            it[ComboBooks.title] = title
            it[ComboBooks.authorId] = authorId
            it[ComboBooks.prequelId] = prequelId
        }
    }

    private fun insertReview(id: Int, bookId: Int, rating: Int) {
        ComboReviews.insert {
            it[ComboReviews.id] = id
            it[ComboReviews.bookId] = bookId
            it[ComboReviews.rating] = rating
        }
    }
}
