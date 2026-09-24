package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.Priority
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import java.math.BigDecimal
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.duration
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll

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
 */
@OptIn(ExperimentalUuidApi::class)
class CursorRoundTripPagingTest {

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(RoundTripProducts)

            insertProduct(1, "11.50", "00000000-0000-4000-8000-000000000005", Priority.HIGH, 1)
            insertProduct(2, "11.05", "00000000-0000-4000-8000-000000000004", Priority.LOW, 30)
            insertProduct(3, "9.99", "00000000-0000-4000-8000-000000000003", Priority.NORMAL, 365)
            insertProduct(4, "100.00", "00000000-0000-4000-8000-000000000002", Priority.LOW, 7)
            insertProduct(5, "0.01", "00000000-0000-4000-8000-000000000001", Priority.HIGH, 90)
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(RoundTripProducts) }
    }

    @Test
    fun `given a decimal sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("price", RoundTripProducts.price)
    }

    @Test
    fun `given a uuid sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("sku", RoundTripProducts.sku)
    }

    @Test
    fun `given an ordinal enum sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("priority", RoundTripProducts.priority)
    }

    @Test
    fun `given a duration sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("warranty", RoundTripProducts.warranty)
    }

    private fun assertPagingMatchesOrdering(sortName: String, column: Column<*>) {
        val expected = withDatabaseContext {
            RoundTripProducts.selectAll()
                .orderBy(column to SortOrder.ASC, RoundTripProducts.id to SortOrder.ASC)
                .map { it[RoundTripProducts.id] }
        }

        val paged = pageThrough("$sortName,asc")

        assertEquals(expected, paged, "Paging by '$sortName' did not visit the rows in query order")
        assertEquals(expected.size, paged.toSet().size, "Paging by '$sortName' repeated or skipped a row")
    }

    /** Walks every page, two rows at a time, so at least two cursors have to decode. */
    private fun pageThrough(sort: String): List<Int> {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val ids = mutableListOf<Int>()
        var cursor: String? = null

        do {
            val request = pagination.request(pageSize = "2", cursor = cursor, sorts = listOf(sort))
            val page = withDatabaseContext { RoundTripProducts.selectAll().paginated(pagination, request) }

            ids += page.items.map { it[RoundTripProducts.id] }
            cursor = page.nextCursor
        } while (cursor != null)

        return ids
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
