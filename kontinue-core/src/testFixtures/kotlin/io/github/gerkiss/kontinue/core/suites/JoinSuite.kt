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

/** One row of the `join_publishers` table. */
data class JoinPublisherRow(val id: Int, val name: String)

/** One row of the `join_authors` table. */
data class JoinAuthorRow(val id: Int, val name: String, val publisherId: Int?)

/** One row of the `join_books` table. */
data class JoinBookRow(val id: Int, val title: String, val authorId: Int?)

/** The rows of every table [JoinSuite] reads. */
data class JoinRows(
    val publishers: List<JoinPublisherRow>,
    val authors: List<JoinAuthorRow>,
    val books: List<JoinBookRow>
)

/**
 * What an adapter provides to run [JoinSuite]: three tables, each with its `id` as its primary key and
 * tie-breaker, and the queries below over them. A book reads `join_books.id`, a pair reads
 * `join_books.id` and `join_authors.id`, either of which the join can leave null.
 *
 * - `join_publishers`: a sort field for `name`
 * - `join_authors`: a nullable `publisher_id` referencing a publisher, sort fields for `name` and
 *   `publisher_id`
 * - `join_books`: a nullable `author_id` referencing an author, a sort field for `title`
 *
 * Every join is on the book's `author_id` and the author's `id`, and on the author's `publisher_id`
 * and the publisher's `id`, and every query selects every column unless it says otherwise.
 */
interface JoinHarness {

    /** Whether the database runs a FULL join. The FULL join tests are skipped where it does not. */
    val supportsFullJoin: Boolean

    /** Creates the tables and inserts [rows]. */
    fun create(rows: JoinRows)

    /** Drops the tables. */
    fun drop()

    /** Books INNER joined with authors; reads the book. */
    val innerJoin: PagedQuery<Int>

    /** Books CROSS joined with authors; reads the pair. */
    val crossJoin: PagedQuery<Pair<Int, Int>>

    /** Books LEFT joined with authors; reads the book. */
    val leftJoin: PagedQuery<Int>

    /** Books RIGHT joined with authors; reads the pair. */
    val rightJoin: PagedQuery<Pair<Int?, Int?>>

    /** Books FULL joined with authors; reads the pair. Only read where [supportsFullJoin]. */
    val fullJoin: PagedQuery<Pair<Int?, Int?>>

    /** Books LEFT joined with an alias of authors named `co_authors`; reads the book. */
    val leftJoinToAlias: PagedQuery<Int>

    /** Books LEFT joined with a subquery selecting every author, aliased `author_rows`; reads the book. */
    val leftJoinToSubquery: PagedQuery<Int>

    /** Books LEFT joined with authors, then LEFT joined with publishers; reads the book. */
    val leftJoinThenLeftJoin: PagedQuery<Int>

    /** Books LEFT joined with authors, then INNER joined with publishers; reads the book. */
    val leftJoinThenInnerJoin: PagedQuery<Int>

    /** Books LEFT joined with authors INNER joined with publishers as one nested join; reads the book. */
    val leftJoinToNestedInnerJoin: PagedQuery<Int>

    /**
     * Books LEFT joined with authors, selecting the book's `id` and `title` and the author's `name`,
     * grouped by the same three; reads the book.
     */
    val groupedLeftJoin: PagedQuery<Int>
}

private val joinRows = JoinRows(
    publishers = listOf(
        JoinPublisherRow(1, "Orbit"),
        JoinPublisherRow(2, "Quill")
    ),
    authors = listOf(
        JoinAuthorRow(1, "Ann", publisherId = 1),
        JoinAuthorRow(2, "Bob", publisherId = null),
        JoinAuthorRow(3, "Cid", publisherId = 2)
    ),
    books = listOf(
        JoinBookRow(1, "Alpha", authorId = 2),
        JoinBookRow(2, "Bravo", authorId = null),
        JoinBookRow(3, "Charlie", authorId = 1),
        JoinBookRow(4, "Delta", authorId = null),
        JoinBookRow(5, "Echo", authorId = 1)
    )
)

/**
 * Paging over every kind of join end to end. Two of the five books have no author and one of the
 * three authors has no book, so the optional side of each outer join holds nulls in keys, names and
 * titles that are not declared nullable. Ann wrote two books, so sorting by the author leaves ties for
 * the tie-breaker. Pages hold one row, so every row but the last becomes the cursor of the next page.
 */
abstract class JoinSuite {

    protected abstract val harness: JoinHarness

    @BeforeTest
    fun setup() {
        harness.create(joinRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region inner and cross join

    @Test
    fun `given an INNER join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.innerJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1, 3, 5), ids)
    }

    @Test
    fun `given an INNER join and author name ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.innerJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(3, 5, 1), ids)
    }

    @Test
    fun `given a CROSS join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.crossJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        val expected = listOf(
            1 to 1, 1 to 2, 1 to 3,
            2 to 1, 2 to 2, 2 to 3,
            3 to 1, 3 to 2, 3 to 3,
            4 to 1, 4 to 2, 4 to 3,
            5 to 1, 5 to 2, 5 to 3
        )
        assertEquals(expected, ids)
    }

    // endregion

    // region left join

    @Test
    fun `given a LEFT join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(2, 4, 3, 5, 1), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,desc")
        )

        assertEquals(listOf(1, 5, 3, 4, 2), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,desc")
        )

        assertEquals(listOf(4, 2, 1, 5, 3), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(2, 4, 3, 5, 1), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,desc")
        )

        assertEquals(listOf(1, 5, 3, 4, 2), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,desc")
        )

        assertEquals(listOf(4, 2, 1, 5, 3), ids)
    }

    @Test
    fun `given a LEFT join, title ascending and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    // endregion

    // region right join

    @Test
    fun `given a RIGHT join and author name ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.rightJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(3 to 1, 5 to 1, 1 to 2, null to 3), ids)
    }

    @Test
    fun `given a RIGHT join and author name descending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.rightJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,desc")
        )

        assertEquals(listOf(null to 3, 1 to 2, 5 to 1, 3 to 1), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.rightJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1 to 2, 3 to 1, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.rightJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(null to 3, 1 to 2, 3 to 1, 5 to 1), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.rightJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1 to 2, 3 to 1, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.rightJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(null to 3, 1 to 2, 3 to 1, 5 to 1), ids)
    }

    // endregion

    // region full join

    @Test
    fun `given a FULL join, title ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        assumeTrue(harness.supportsFullJoin)
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.fullJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a FULL join, title ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        assumeTrue(harness.supportsFullJoin)
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.fullJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(null to 3, 1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1), ids)
    }

    @Test
    fun `given a FULL join, author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        assumeTrue(harness.supportsFullJoin)
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.fullJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(3 to 1, 5 to 1, 1 to 2, null to 3, 2 to null, 4 to null), ids)
    }

    @Test
    fun `given a FULL join, author name ascending and NULLS_FIRST, when paged through, then every row is visited once in order`() {
        assumeTrue(harness.supportsFullJoin)
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.fullJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(2 to null, 4 to null, 3 to 1, 5 to 1, 1 to 2, null to 3), ids)
    }

    @Test
    fun `given a FULL join, title ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        assumeTrue(harness.supportsFullJoin)
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.fullJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a FULL join, title ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        assumeTrue(harness.supportsFullJoin)
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.fullJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(null to 3, 1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1), ids)
    }

    // endregion

    // region join shapes

    @Test
    fun `given a LEFT join to an alias, its author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoinToAlias,
            pageSize = 1,
            sorts = listOf("co_authors.name,asc")
        )

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join to a subquery, its author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoinToSubquery,
            pageSize = 1,
            sorts = listOf("author_rows.name,asc")
        )

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join followed by another LEFT join, publisher name ascending and NULLS_FIRST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoinThenLeftJoin,
            pageSize = 1,
            sorts = listOf("join_publishers.name,asc")
        )

        assertEquals(listOf(1, 2, 4, 3, 5), ids)
    }

    @Test
    fun `given a LEFT join followed by an INNER join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoinThenInnerJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(3, 5), ids)
    }

    /** Bob has no publisher, so the nested INNER join drops him and his book is left without an author. */
    @Test
    fun `given a LEFT join to a nested INNER join, author name descending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoinToNestedInnerJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,desc")
        )

        assertEquals(listOf(5, 3, 4, 2, 1), ids)
    }

    @Test
    fun `given a grouped LEFT join and title ascending, when paged through, then every group is visited once in order`() {
        val pagination = Pagination(paginationConfig())

        val ids = pageThrough(
            pagination = pagination,
            query = harness.groupedLeftJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    // endregion

    // region declared nullable column on the optional side

    /** Bob's publisher is null in his row, while the books without an author get a null from the join. */
    @Test
    fun `given a LEFT join, the author's nullable publisher id descending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("join_authors.publisher_id,desc")
        )

        assertEquals(listOf(5, 3, 4, 2, 1), ids)
    }

    // endregion

    // region explicit tie-breaker

    @Test
    fun `given a LEFT join, a tie-breaker passed in with the author's key and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val options = PagingOptions(tieBreaker = listOf("join_books.id", "join_authors.id"))

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("title,asc"),
            options = options
        )

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    // endregion

    // region nullable sort field policy

    @Test
    fun `given a LEFT join and the ERROR nullable sort field policy, when paginated by author name, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "1", sorts = listOf("join_authors.name,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            harness.leftJoin.page(pagination, request)
        }

        assertContains(exception.message.orEmpty(), "join_authors.name")
    }

    @Test
    fun `given a LEFT join, the ERROR nullable sort field policy and title ascending, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.leftJoin,
            pageSize = 1,
            sorts = listOf("title,asc")
        )

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    @Test
    fun `given an INNER join, the ERROR nullable sort field policy and author name ascending, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)

        val ids = pageThrough(
            pagination = pagination,
            query = harness.innerJoin,
            pageSize = 1,
            sorts = listOf("join_authors.name,asc")
        )

        assertEquals(listOf(3, 5, 1), ids)
    }

    // endregion
}
