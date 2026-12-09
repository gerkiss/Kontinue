package io.github.gerkiss.kontinue.core.suites

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import java.math.BigDecimal
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/** The values of the `priority` column, stored by their ordinal, so `LOW` sorts first. */
enum class RoundTripPriority { LOW, NORMAL, HIGH }

/** One row of the `round_trip_products` table. */
@OptIn(ExperimentalUuidApi::class)
data class RoundTripProductRow(
    val id: Int,
    val price: BigDecimal,
    val sku: Uuid,
    val priority: RoundTripPriority,
    val warranty: Duration
)

/**
 * What an adapter provides to run [CursorRoundTripSuite]: a `round_trip_products` table with `id` as
 * its primary key and a sort field registered for each of the other columns, in the column type the
 * adapter stores such a value in: `price` a decimal of scale 2, `sku` a UUID, `priority` an enum
 * stored by its ordinal and `warranty` a duration.
 */
interface CursorRoundTripHarness {

    /** Creates the table and inserts [rows]. */
    fun create(rows: List<RoundTripProductRow>)

    /** Drops the table. */
    fun drop()

    /** Selects every row of the table and reads each one's `id`. */
    val products: PagedQuery<Int>
}

@OptIn(ExperimentalUuidApi::class)
private val roundTripProductRows = listOf(
    RoundTripProductRow(1, BigDecimal("11.50"), Uuid.parse("00000000-0000-4000-8000-000000000005"), RoundTripPriority.HIGH, 1.days),
    RoundTripProductRow(2, BigDecimal("11.05"), Uuid.parse("00000000-0000-4000-8000-000000000004"), RoundTripPriority.LOW, 30.days),
    RoundTripProductRow(3, BigDecimal("9.99"), Uuid.parse("00000000-0000-4000-8000-000000000003"), RoundTripPriority.NORMAL, 365.days),
    RoundTripProductRow(4, BigDecimal("100.00"), Uuid.parse("00000000-0000-4000-8000-000000000002"), RoundTripPriority.LOW, 7.days),
    RoundTripProductRow(5, BigDecimal("0.01"), Uuid.parse("00000000-0000-4000-8000-000000000001"), RoundTripPriority.HIGH, 90.days)
)

/**
 * Paging end to end on the column types whose stored form differs most from their cursor text: a
 * decimal, a UUID, an ordinal enum and a duration.
 *
 * Each test pages all the way through and compares the rows it visited with the order their values
 * have. That is the assertion that matters here, because a cursor value can decode without throwing
 * and still land in the wrong place, which no round-trip check on the value alone would catch.
 */
abstract class CursorRoundTripSuite {

    protected abstract val harness: CursorRoundTripHarness

    @BeforeTest
    fun setup() {
        harness.create(roundTripProductRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region normal mode

    @Test
    fun `given a decimal sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "price,asc")

        assertEquals(listOf(5, 3, 2, 1, 4), ids)
    }

    @Test
    fun `given a uuid sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "sku,asc")

        assertEquals(listOf(5, 4, 3, 2, 1), ids)
    }

    @Test
    fun `given an ordinal enum sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "priority,asc")

        assertEquals(listOf(2, 4, 3, 1, 5), ids)
    }

    @Test
    fun `given a duration sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "warranty,asc")

        assertEquals(listOf(1, 4, 2, 5, 3), ids)
    }

    // endregion

    // region fast mode

    @Test
    fun `given a decimal sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "price,asc")

        assertEquals(listOf(5, 3, 2, 1, 4), ids)
    }

    @Test
    fun `given a uuid sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "sku,asc")

        assertEquals(listOf(5, 4, 3, 2, 1), ids)
    }

    @Test
    fun `given an ordinal enum sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "priority,asc")

        assertEquals(listOf(2, 4, 3, 1, 5), ids)
    }

    @Test
    fun `given a duration sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "warranty,asc")

        assertEquals(listOf(1, 4, 2, 5, 3), ids)
    }

    // endregion

    // region direction

    @Test
    fun `given an ordinal enum sort column, the DESC direction and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "priority,desc")

        assertEquals(listOf(5, 1, 3, 4, 2), ids)
    }

    @Test
    fun `given an ordinal enum sort column, the DESC direction and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "priority,desc")

        assertEquals(listOf(5, 1, 3, 4, 2), ids)
    }

    // endregion

    private fun pageThroughIds(pagination: Pagination, vararg sorts: String): List<Int> =
        pageThrough(pagination, harness.products, sorts = sorts.toList())
}
