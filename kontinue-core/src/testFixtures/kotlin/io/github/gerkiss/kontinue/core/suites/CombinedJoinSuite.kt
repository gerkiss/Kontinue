package io.github.gerkiss.kontinue.core.suites

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import org.junit.Assume.assumeTrue
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** One row of the `combined_authors` table. */
data class CombinedAuthorRow(val id: Int, val name: String)

/** One row of the `combined_books` table. */
data class CombinedBookRow(val id: Int, val title: String, val authorId: Int?, val prequelId: Int?)

/** One row of the `combined_reviews` table. */
data class CombinedReviewRow(val id: Int, val bookId: Int, val rating: Int)

/** The rows of every table [CombinedJoinSuite] reads. */
data class CombinedJoinRows(
    val authors: List<CombinedAuthorRow>,
    val books: List<CombinedBookRow>,
    val reviews: List<CombinedReviewRow>
)

/**
 * What an adapter provides to run [CombinedJoinSuite]: three tables, each with its `id` as its
 * primary key and tie-breaker, and the queries below over them.
 *
 * - `combined_authors`: a sort field for `name`
 * - `combined_books`: a nullable `author_id` referencing an author, a nullable `prequel_id` holding the id
 *   of another book, a sort field for `title`
 * - `combined_reviews`: a `book_id` referencing a book, a sort field for `rating`
 *
 * A book joins its author on `author_id`, its reviews on their `book_id`, and its sequels, an alias of
 * the books named `sequels`, on their `prequel_id`. Every query selects every column unless it says
 * otherwise.
 */
interface CombinedJoinHarness {

    /** Whether the database runs a FULL join. The FULL join tests are skipped where it does not. */
    val supportsFullJoin: Boolean

    /** Creates the tables and inserts [rows]. */
    fun create(rows: CombinedJoinRows)

    /** Drops the tables. */
    fun drop()

    /** Books LEFT joined with their sequels; reads the book's `id` and the sequel's `id`, or null. */
    val leftSelfJoin: PagedQuery<Pair<Int, Int?>>

    /**
     * Books LEFT joined with their sequels, selecting the book's `id` and `title` and a count of the
     * sequels' `id`, grouped by the book's `id` and `title`; reads the book's `id`.
     */
    val groupedLeftSelfJoin: PagedQuery<Int>

    /**
     * Books LEFT joined with their authors, selecting the author's `name` and a count of the books'
     * `id`, grouped by the author's `name`; reads the `name`, or null.
     */
    val leftJoinGroupedByAuthor: PagedQuery<String?>

    /** The same as [leftJoinGroupedByAuthor], as authors RIGHT joined with the books. */
    val rightJoinGroupedByAuthor: PagedQuery<String?>

    /**
     * The same as [leftJoinGroupedByAuthor], as books FULL joined with the authors. Only read where
     * [supportsFullJoin].
     */
    val fullJoinGroupedByAuthor: PagedQuery<String?>

    /**
     * Books LEFT joined with their authors and then with their reviews, selecting the book's `id` and
     * `title`, the author's `name` and a count of the reviews' `id`, grouped by the book's `id` and
     * `title` and the author's `name`; reads the book's `id`.
     */
    val twoLeftJoinsGroupedByBook: PagedQuery<Int>

    /** Books LEFT joined with their reviews; reads the book's `id` and the review's `id`, or null. */
    val leftJoinToReviews: PagedQuery<Pair<Int, Int?>>

    /**
     * Every row of a subquery named `book_rows` that selects the book's `id` and `title` and the
     * author's `name` from books LEFT joined with their authors; reads the subquery's book `id`.
     */
    val fromSubqueryOverLeftJoin: PagedQuery<Int>

    /**
     * Books LEFT joined with a subquery named `review_counts` that selects each `book_id` with a count
     * of its reviews, grouped by `book_id`, selecting the book's `id` and `title` and the subquery's
     * `book_id`; reads the book's `id`.
     */
    val leftJoinToGroupedSubquery: PagedQuery<Int>
}

private val combinedJoinRows = CombinedJoinRows(
    authors = listOf(
        CombinedAuthorRow(1, "Ann"),
        CombinedAuthorRow(2, "Bob"),
        CombinedAuthorRow(3, "Cid")
    ),
    books = listOf(
        CombinedBookRow(1, "Alpha", authorId = 1, prequelId = null),
        CombinedBookRow(2, "Bravo", authorId = null, prequelId = 1),
        CombinedBookRow(3, "Charlie", authorId = 1, prequelId = 1),
        CombinedBookRow(4, "Delta", authorId = 2, prequelId = null),
        CombinedBookRow(5, "Echo", authorId = null, prequelId = 4)
    ),
    reviews = listOf(
        CombinedReviewRow(1, bookId = 1, rating = 5),
        CombinedReviewRow(2, bookId = 1, rating = 3),
        CombinedReviewRow(3, bookId = 3, rating = 4),
        CombinedReviewRow(4, bookId = 4, rating = 2)
    )
)

/**
 * Paging over joins, self-joins, grouping and subqueries combined in one query, end to end.
 *
 * Ann wrote Alpha and Charlie, Bob wrote Delta, Cid wrote nothing, and Bravo and Echo have no
 * author. Bravo and Charlie are sequels of Alpha, Echo is the sequel of Delta. Alpha has two reviews,
 * Charlie and Delta one each, Bravo and Echo none. So every outer join leaves null rows on its
 * optional side, and the self-join and the reviews fan a book out to several rows. Pages hold one
 * row, so every row but the last becomes the cursor of the next page.
 */
abstract class CombinedJoinSuite {

    protected abstract val harness: CombinedJoinHarness

    @BeforeTest
    fun setup() {
        harness.create(combinedJoinRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region self-join with an outer join

    @Test
    fun `given a LEFT self-join, sequel title descending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftSelfJoin,
            pageSize = 1,
            sorts = listOf("sequels.title,desc")
        )

        assertEquals(listOf(4 to 5, 1 to 3, 1 to 2, 5 to null, 3 to null, 2 to null), ids)
    }

    @Test
    fun `given a grouped LEFT self-join and title descending, when paged through, then every group is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.groupedLeftSelfJoin,
            pageSize = 1,
            sorts = listOf("title,desc")
        )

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

        val names = pageThrough(
            pagination = pagination,
            query = harness.leftJoinGroupedByAuthor,
            pageSize = 1,
            sorts = listOf("combined_authors.name,desc")
        )

        assertEquals(listOf(null, "Bob", "Ann"), names)
    }

    @Test
    fun `given a RIGHT join grouped by author name, author name ascending and NULLS_LAST, when paged through, then every group is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val names = pageThrough(
            pagination = pagination,
            query = harness.rightJoinGroupedByAuthor,
            pageSize = 1,
            sorts = listOf("combined_authors.name,asc")
        )

        assertEquals(listOf("Ann", "Bob", null), names)
    }

    @Test
    fun `given a FULL join grouped by author name, author name ascending and NULLS_FIRST, when paged through, then every group is visited once in order`() {
        assumeTrue(harness.supportsFullJoin)
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)

        val names = pageThrough(
            pagination = pagination,
            query = harness.fullJoinGroupedByAuthor,
            pageSize = 1,
            sorts = listOf("combined_authors.name,asc")
        )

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

        val ids = pageThrough(
            pagination = pagination,
            query = harness.twoLeftJoinsGroupedByBook,
            pageSize = 1,
            sorts = listOf("combined_authors.name,asc")
        )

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

        val ids = pageThrough(
            pagination = pagination,
            query = harness.twoLeftJoinsGroupedByBook,
            pageSize = 1,
            sorts = listOf("combined_authors.name,asc")
        )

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

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoinToReviews,
            pageSize = 1,
            sorts = listOf("combined_reviews.rating,desc")
        )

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

        val ids = pageThrough(
            pagination = pagination,
            query = harness.fromSubqueryOverLeftJoin,
            pageSize = 1,
            sorts = listOf("book_rows.name,asc")
        )

        assertEquals(listOf(1, 3, 4, 2, 5), ids)
    }

    @Test
    fun `given a query selecting from a subquery over a LEFT join and the ERROR nullable sort field policy, when paginated by author name, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "1", sorts = listOf("book_rows.name,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            harness.fromSubqueryOverLeftJoin.page(pagination, request)
        }

        assertContains(exception.message.orEmpty(), "book_rows.name")
    }

    @Test
    fun `given a LEFT join to a grouped subquery, a tie-breaker passed in with the book's key and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val options = PagingOptions(tieBreaker = listOf("combined_books.id"))

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoinToGroupedSubquery,
            pageSize = 1,
            sorts = listOf("title,asc"),
            options = options
        )

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    // endregion
}
