package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.Priority
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import io.github.gerkiss.kontinue.exposed.utils.toSortOrder
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.duration
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.math.BigDecimal
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
private object RoundTripProducts : Table("round_trip_products"), SortableTable {
    val id = integer("id")
    val price = decimal("price", 10, 2)
    val sku = uuid("sku")
    val priority = enumeration<Priority>("priority")
    val warranty = duration("warranty")

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(price)
        field(sku)
        field(priority)
        field(warranty)
    }
}

/**
 * Paging end to end on the column types whose stored form differs most from their cursor text: a
 * decimal, a UUID, an ordinal enum and a duration.
 *
 * Each test pages all the way through and compares the result against the same query ordered in one
 * go. That is the assertion that matters here, because a cursor value can decode without throwing
 * and still land in the wrong place, which no round-trip check on the value alone would catch.
 *
 * The Fast mode pages also run on SQLite, a database that seeks on row values, where the cursor's
 * values reach the database inside a row value bound rather than a single comparison.
 */
@OptIn(ExperimentalUuidApi::class)
class CursorRoundTripPagingTest {

    private val databases = listOf(TestDatabase.default, TestDatabase.sqlite).distinct()

    @BeforeTest
    fun setup() {
        databases.forEach { database ->
            transaction(database) {
                SchemaUtils.create(RoundTripProducts)

                insertProduct(1, "11.50", "00000000-0000-4000-8000-000000000005", Priority.HIGH, 1)
                insertProduct(2, "11.05", "00000000-0000-4000-8000-000000000004", Priority.LOW, 30)
                insertProduct(3, "9.99", "00000000-0000-4000-8000-000000000003", Priority.NORMAL, 365)
                insertProduct(4, "100.00", "00000000-0000-4000-8000-000000000002", Priority.LOW, 7)
                insertProduct(5, "0.01", "00000000-0000-4000-8000-000000000001", Priority.HIGH, 90)
            }
        }
    }

    @AfterTest
    fun teardown() {
        databases.forEach { database ->
            transaction(database) { SchemaUtils.drop(RoundTripProducts) }
        }
    }

    // region normal mode

    @Test
    fun `given a decimal sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "price",
            column = RoundTripProducts.price,
            predicateMode = PredicateMode.NORMAL
        )
    }

    @Test
    fun `given a uuid sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "sku",
            column = RoundTripProducts.sku,
            predicateMode = PredicateMode.NORMAL
        )
    }

    @Test
    fun `given an ordinal enum sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "priority",
            column = RoundTripProducts.priority,
            predicateMode = PredicateMode.NORMAL
        )
    }

    @Test
    fun `given a duration sort column and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "warranty",
            column = RoundTripProducts.warranty,
            predicateMode = PredicateMode.NORMAL
        )
    }

    // endregion

    // region fast mode

    @Test
    fun `given a decimal sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "price",
            column = RoundTripProducts.price,
            predicateMode = PredicateMode.FAST
        )
    }

    @Test
    fun `given a uuid sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "sku",
            column = RoundTripProducts.sku,
            predicateMode = PredicateMode.FAST
        )
    }

    @Test
    fun `given an ordinal enum sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "priority",
            column = RoundTripProducts.priority,
            predicateMode = PredicateMode.FAST
        )
    }

    @Test
    fun `given a duration sort column and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "warranty",
            column = RoundTripProducts.warranty,
            predicateMode = PredicateMode.FAST
        )
    }

    // endregion

    // region fast mode on a database that seeks on row values

    @Test
    fun `given a decimal sort column, the FAST predicate mode and SQLite, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "price",
            column = RoundTripProducts.price,
            predicateMode = PredicateMode.FAST,
            database = TestDatabase.sqlite
        )
    }

    @Test
    fun `given a uuid sort column, the FAST predicate mode and SQLite, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "sku",
            column = RoundTripProducts.sku,
            predicateMode = PredicateMode.FAST,
            database = TestDatabase.sqlite
        )
    }

    @Test
    fun `given an ordinal enum sort column, the FAST predicate mode and SQLite, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "priority",
            column = RoundTripProducts.priority,
            predicateMode = PredicateMode.FAST,
            database = TestDatabase.sqlite
        )
    }

    @Test
    fun `given a duration sort column, the FAST predicate mode and SQLite, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "warranty",
            column = RoundTripProducts.warranty,
            predicateMode = PredicateMode.FAST,
            database = TestDatabase.sqlite
        )
    }

    // endregion

    // region direction

    @Test
    fun `given an ordinal enum sort column, the DESC direction and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "priority",
            column = RoundTripProducts.priority,
            predicateMode = PredicateMode.NORMAL,
            direction = SortDirection.DESC
        )
    }

    @Test
    fun `given an ordinal enum sort column, the DESC direction and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        assertPagingMatchesOrdering(
            sortName = "priority",
            column = RoundTripProducts.priority,
            predicateMode = PredicateMode.FAST,
            direction = SortDirection.DESC
        )
    }

    // endregion

    /** Pages by [column] on [database] under [predicateMode], and compares with the same query ordered in one go. */
    private fun assertPagingMatchesOrdering(
        sortName: String,
        column: Column<*>,
        predicateMode: PredicateMode,
        direction: SortDirection = SortDirection.ASC,
        database: Database = TestDatabase.default
    ) {
        val expected = transaction(database) {
            RoundTripProducts.selectAll()
                .orderBy(column to direction.toSortOrder(), RoundTripProducts.id to SortOrder.ASC)
                .map { it[RoundTripProducts.id] }
        }

        val paged = pageThroughIds("$sortName,${direction.name.lowercase()}", predicateMode, database)

        assertEquals(expected, paged, "Paging by '$sortName' did not visit every row once in query order")
    }

    private fun pageThroughIds(sort: String, predicateMode: PredicateMode, database: Database): List<Int> {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            this.predicateMode = predicateMode
        }
        val pagination = Pagination(config)

        return pageThrough(
            pagination,
            query = { RoundTripProducts.selectAll() },
            sorts = listOf(sort),
            database = database
        ) { it[RoundTripProducts.id] }
    }

    private fun insertProduct(id: Int, price: String, sku: String, priority: Priority, warrantyDays: Int) {
        RoundTripProducts.insert {
            it[RoundTripProducts.id] = id
            it[RoundTripProducts.price] = BigDecimal(price)
            it[RoundTripProducts.sku] = Uuid.parse(sku)
            it[RoundTripProducts.priority] = priority
            it[RoundTripProducts.warranty] = warrantyDays.days
        }
    }
}
