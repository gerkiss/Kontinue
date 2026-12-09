package io.github.gerkiss.kontinue.core.suites

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** One row of the books table. */
data class TieBookRow(val id: Int, val title: String)

/** One row of the reviews table, which references a book. */
data class TieReviewRow(val id: Int, val bookId: Int, val rating: Int)

/** One row of the table keyed by a text `isbn`. */
data class TieIsbnRow(val isbn: String, val title: String)

/** One row of the table keyed by a UUID `id`. */
@OptIn(ExperimentalUuidApi::class)
data class TieSessionRow(val id: Uuid, val label: String)

/** One row of the table keyed by the pair of `room` and `position`. */
data class TieShelfRow(val room: String, val position: Long, val label: String)

/** The rows of every table [TieBreakerSuite] reads. */
data class TieBreakerRows(
    val books: List<TieBookRow>,
    val reviews: List<TieReviewRow>,
    val isbns: List<TieIsbnRow>,
    val sessions: List<TieSessionRow>,
    val shelves: List<TieShelfRow>
)

/**
 * What an adapter provides to run [TieBreakerSuite]: five tables, each with its primary key as its
 * tie-breaker and nothing else declared, and the queries below over them.
 *
 * - `tie_books`: `id` key, a sort field for `title`
 * - `tie_reviews`: `id` key, `book_id` referencing a book, a sort field for `rating`
 * - `tie_isbn`: a text `isbn` key, a sort field for `title`
 * - `tie_session`: a UUID `id` key, a sort field for `label`
 * - `tie_shelf`: a composite key of a text `room` and a numeric `position`, a sort field for `label`
 */
interface TieBreakerHarness {

    /** Creates the tables and inserts [rows]. */
    fun create(rows: TieBreakerRows)

    /** Drops the tables. */
    fun drop()

    /** Books inner joined with their reviews, every column selected; reads the review's `id`. */
    val bookReviews: PagedQuery<Int>

    /**
     * Books inner joined with their reviews, selecting the book's `id`, the review's `rating` and a
     * count, grouped by the book's `id` and the review's `rating`; reads the book's `id` and the
     * `rating`.
     */
    val ratingGroups: PagedQuery<Pair<Int, Int>>

    /**
     * Reviews inner joined on the same book with an alias of themselves named `other_reviews`,
     * selecting both sides' `id` and `rating`; reads this side's `id` and the other side's `id`.
     */
    val reviewPairs: PagedQuery<Pair<Int, Int>>

    /** Every row of `tie_isbn`; reads the `isbn`. */
    val isbns: PagedQuery<String>

    /** Every row of `tie_session`; reads the `label`. */
    val sessionLabels: PagedQuery<String>

    /** Every row of `tie_shelf`; reads the `room` and the `position`. */
    val shelfKeys: PagedQuery<Pair<String, Long>>
}

@OptIn(ExperimentalUuidApi::class)
private val tieBreakerRows = TieBreakerRows(
    books = listOf(TieBookRow(1, "Alpha"), TieBookRow(2, "Bravo")),
    reviews = (1..6).map { n -> TieReviewRow(id = n, bookId = if (n <= 3) 1 else 2, rating = n) },
    // Inserted out of key order, so paging can only come out sorted if the key is honoured.
    isbns = listOf(
        TieIsbnRow("978-3", "Gamma"),
        TieIsbnRow("978-1", "Alpha"),
        TieIsbnRow("978-5", "Epsilon"),
        TieIsbnRow("978-2", "Beta")
    ),
    sessions = listOf(3, 1, 4, 2).map { n ->
        TieSessionRow(Uuid.parse("00000000-0000-0000-0000-00000000000$n"), "session-$n")
    },
    shelves = listOf("B" to 2L, "A" to 1L, "B" to 1L, "A" to 2L, "A" to 3L).map { (room, position) ->
        TieShelfRow(room, position, "$room$position")
    }
)

/**
 * Paging end to end on the tie-breakers a query derives or is given: joins and self-joins that fan
 * out, grouping that leaves several groups per key, and primary keys that are not numbers.
 *
 * Two books have three reviews each, so joining on the book repeats the driving table's key.
 */
abstract class TieBreakerSuite {

    protected abstract val harness: TieBreakerHarness

    @BeforeTest
    fun setup() {
        harness.create(tieBreakerRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region fan-out joins

    @Test
    fun `given a fan-out join and title ascending, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val ids = pageThrough(pagination, harness.bookReviews, sorts = listOf("title,asc"))

        assertEquals(listOf(1, 2, 3, 4, 5, 6), ids)
    }

    // endregion

    // region grouping

    @Test
    fun `given a query grouped by a key and a non-key column, when paged through, then every group is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val groups = pageThrough(pagination, harness.ratingGroups)

        assertEquals(listOf(1 to 1, 1 to 2, 1 to 3, 2 to 4, 2 to 5, 2 to 6), groups)
    }

    // endregion

    // region self-joins

    @Test
    fun `given a fan-out self-join, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val pairs = pageThrough(pagination, harness.reviewPairs)

        val expected = listOf(
            1 to 1, 1 to 2, 1 to 3, 2 to 1, 2 to 2, 2 to 3, 3 to 1, 3 to 2, 3 to 3,
            4 to 4, 4 to 5, 4 to 6, 5 to 4, 5 to 5, 5 to 6, 6 to 4, 6 to 5, 6 to 6
        )
        assertEquals(expected, pairs)
    }

    @Test
    fun `given a fan-out self-join and a composite explicit tie-breaker led by the other side, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val options = PagingOptions(tieBreaker = listOf("other_reviews.id", "tie_reviews.id"))

        val pairs = pageThrough(pagination, harness.reviewPairs, options = options)

        val expected = listOf(
            1 to 1, 2 to 1, 3 to 1, 1 to 2, 2 to 2, 3 to 2, 1 to 3, 2 to 3, 3 to 3,
            4 to 4, 5 to 4, 6 to 4, 4 to 5, 5 to 5, 6 to 5, 4 to 6, 5 to 6, 6 to 6
        )
        assertEquals(expected, pairs)
    }

    // endregion

    // region primary keys that are not numbers

    @Test
    fun `given a text primary key, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val isbns = pageThrough(pagination, harness.isbns)

        assertEquals(listOf("978-1", "978-2", "978-3", "978-5"), isbns)
    }

    @Test
    fun `given a UUID primary key, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val labels = pageThrough(pagination, harness.sessionLabels)

        assertEquals(listOf("session-1", "session-2", "session-3", "session-4"), labels)
    }

    @Test
    fun `given a composite primary key of mixed types, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val keys = pageThrough(pagination, harness.shelfKeys)

        assertEquals(listOf("A" to 1L, "A" to 2L, "A" to 3L, "B" to 1L, "B" to 2L), keys)
    }

    // endregion
}
