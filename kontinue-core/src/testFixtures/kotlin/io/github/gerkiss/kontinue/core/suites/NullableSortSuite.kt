package io.github.gerkiss.kontinue.core.suites

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** One row of the scores table: [team] is never null, [score] and [bonus] can be. */
data class NullableScoreRow(val id: Int, val team: String, val score: Int?, val bonus: Int?)

/**
 * What an adapter provides to run [NullableSortSuite]: a `scores` table with a sort field
 * registered for `team`, `score` and `bonus`, and `id` as its primary key.
 */
interface NullableSortHarness {

    /** Creates the table and inserts [rows]. */
    fun create(rows: List<NullableScoreRow>)

    /** Drops the table. */
    fun drop()

    /** Selects every row of the table and reads each one's `id`. */
    val scores: PagedQuery<Int>
}

private val scoreRows = listOf(
    NullableScoreRow(1, "red", 3, 5),
    NullableScoreRow(2, "blue", null, 4),
    NullableScoreRow(3, "red", 1, null),
    NullableScoreRow(4, "blue", 3, null),
    NullableScoreRow(5, "red", null, null),
    NullableScoreRow(6, "blue", 2, 4),
    NullableScoreRow(7, "red", null, 4),
    NullableScoreRow(8, "blue", 1, 5),
    NullableScoreRow(9, "red", 3, 4),
    NullableScoreRow(10, "blue", null, null),
    NullableScoreRow(11, "red", 2, 5)
)

/**
 * Paging by a nullable field end to end: on its own, after another field and before a second
 * nullable field, with its null rows first and last, in both predicate modes. The scores repeat
 * and four of the eleven rows hold null, so pages of two end on a value, inside the null rows
 * and on the boundary between them.
 */
abstract class NullableSortSuite {

    protected abstract val harness: NullableSortHarness

    @BeforeTest
    fun setup() {
        harness.create(scoreRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region score, NORMAL predicate mode

    @Test
    fun `given score ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(3, 8, 6, 11, 1, 4, 9, 2, 5, 7, 10), ids)
    }

    @Test
    fun `given score ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(2, 5, 7, 10, 3, 8, 6, 11, 1, 4, 9), ids)
    }

    @Test
    fun `given score descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(9, 4, 1, 11, 6, 8, 3, 10, 7, 5, 2), ids)
    }

    @Test
    fun `given score descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(10, 7, 5, 2, 9, 4, 1, 11, 6, 8, 3), ids)
    }

    // endregion

    // region score, FAST predicate mode

    @Test
    fun `given score ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(3, 8, 6, 11, 1, 4, 9, 2, 5, 7, 10), ids)
    }

    @Test
    fun `given score ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(2, 5, 7, 10, 3, 8, 6, 11, 1, 4, 9), ids)
    }

    @Test
    fun `given score descending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(9, 4, 1, 11, 6, 8, 3, 10, 7, 5, 2), ids)
    }

    @Test
    fun `given score descending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(10, 7, 5, 2, 9, 4, 1, 11, 6, 8, 3), ids)
    }

    // endregion

    // region team then score, NORMAL predicate mode

    @Test
    fun `given team ascending then score ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(8, 6, 4, 2, 10, 3, 11, 1, 9, 5, 7), ids)
    }

    @Test
    fun `given team ascending then score ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(2, 10, 8, 6, 4, 5, 7, 3, 11, 1, 9), ids)
    }

    @Test
    fun `given team ascending then score descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(4, 6, 8, 10, 2, 9, 1, 11, 3, 7, 5), ids)
    }

    @Test
    fun `given team ascending then score descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(10, 2, 4, 6, 8, 7, 5, 9, 1, 11, 3), ids)
    }

    // endregion

    // region team then score, FAST predicate mode

    @Test
    fun `given team ascending then score ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(8, 6, 4, 2, 10, 3, 11, 1, 9, 5, 7), ids)
    }

    @Test
    fun `given team ascending then score ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(2, 10, 8, 6, 4, 5, 7, 3, 11, 1, 9), ids)
    }

    @Test
    fun `given team ascending then score descending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(4, 6, 8, 10, 2, 9, 1, 11, 3, 7, 5), ids)
    }

    @Test
    fun `given team ascending then score descending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(10, 2, 4, 6, 8, 7, 5, 9, 1, 11, 3), ids)
    }

    // endregion

    // region score then bonus, NORMAL predicate mode

    @Test
    fun `given score ascending then bonus ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(8, 3, 6, 11, 9, 1, 4, 2, 7, 5, 10), ids)
    }

    @Test
    fun `given score ascending then bonus ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(5, 10, 2, 7, 3, 8, 6, 11, 4, 9, 1), ids)
    }

    @Test
    fun `given score descending then bonus descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", "bonus,desc")

        assertEquals(listOf(1, 9, 4, 11, 6, 8, 3, 7, 2, 10, 5), ids)
    }

    @Test
    fun `given score descending then bonus descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", "bonus,desc")

        assertEquals(listOf(10, 5, 7, 2, 4, 1, 9, 11, 6, 3, 8), ids)
    }

    // endregion

    // region score then bonus, FAST predicate mode

    @Test
    fun `given score ascending then bonus ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(8, 3, 6, 11, 9, 1, 4, 2, 7, 5, 10), ids)
    }

    @Test
    fun `given score ascending then bonus ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(5, 10, 2, 7, 3, 8, 6, 11, 4, 9, 1), ids)
    }

    @Test
    fun `given score descending then bonus descending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", "bonus,desc")

        assertEquals(listOf(1, 9, 4, 11, 6, 8, 3, 7, 2, 10, 5), ids)
    }

    @Test
    fun `given score descending then bonus descending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", "bonus,desc")

        assertEquals(listOf(10, 5, 7, 2, 4, 1, 9, 11, 6, 3, 8), ids)
    }

    // endregion

    // region page ending on the null boundary

    /** Seven rows hold a score, so a page of seven ends on the last value and the next one holds only nulls. */
    @Test
    fun `given score descending, NULLS_LAST and a page ending on the last value, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", pageSize = 7)

        assertEquals(listOf(9, 4, 1, 11, 6, 8, 3, 10, 7, 5, 2), ids)
    }

    // endregion

    private fun pageThroughIds(pagination: Pagination, vararg sorts: String, pageSize: Int = 2): List<Int> =
        pageThrough(pagination, harness.scores, pageSize = pageSize, sorts = sorts.toList())
}
