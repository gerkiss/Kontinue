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

/** One row of the row value scores table: [team] is never null, [score] and [bonus] can be. */
data class RowValueScoreRow(val id: Int, val team: String, val score: Int?, val bonus: Int?)

/**
 * What an adapter provides to run [RowValueSuite]: a scores table with a sort field registered for
 * `team`, `score` and `bonus`, and `id` as its primary key, on a database where the adapter bounds
 * Fast mode with a row value.
 */
interface RowValueHarness {

    /** Creates the table and inserts [rows]. */
    fun create(rows: List<RowValueScoreRow>)

    /** Drops the table. */
    fun drop()

    /** Selects every row of the table and reads each one's `id`. */
    val scores: PagedQuery<Int>
}

private val rowValueScoreRows = listOf(
    RowValueScoreRow(1, "red", 3, 5),
    RowValueScoreRow(2, "blue", null, 4),
    RowValueScoreRow(3, "red", 1, null),
    RowValueScoreRow(4, "blue", 3, null),
    RowValueScoreRow(5, "red", null, null),
    RowValueScoreRow(6, "blue", 2, 4),
    RowValueScoreRow(7, "red", null, 4),
    RowValueScoreRow(8, "blue", 1, 5),
    RowValueScoreRow(9, "red", 3, 4),
    RowValueScoreRow(10, "blue", null, null),
    RowValueScoreRow(11, "red", 2, 5)
)

/**
 * Paging end to end in Fast mode on a database that seeks on row values, so the bound in front of
 * the cursor's condition is a row value over several sort fields, such as `(team, score, id) >= (?, ?, ?)`.
 * The teams and the scores repeat and four of the eleven rows hold no score, so pages of two end
 * inside groups of equal values, inside the null rows and on the boundary between them.
 */
abstract class RowValueSuite {

    protected abstract val harness: RowValueHarness

    @BeforeTest
    fun setup() {
        harness.create(rowValueScoreRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region row value over non-nullable fields

    @Test
    fun `given team ascending and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc")

        assertEquals(listOf(2, 4, 6, 8, 10, 1, 3, 5, 7, 9, 11), ids)
    }

    // endregion

    // region row value with a nullable field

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

    @Test
    fun `given team then score ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(2, 10, 8, 6, 4, 5, 7, 3, 11, 1, 9), ids)
    }

    // endregion

    // region row value with two nullable fields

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

    // region bound that stops early

    @Test
    fun `given team then score ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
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

    private fun pageThroughIds(pagination: Pagination, vararg sorts: String): List<Int> =
        pageThrough(pagination, harness.scores, sorts = sorts.toList())
}
