package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.helpers.Priority
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.duration
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import java.math.BigDecimal
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

@OptIn(ExperimentalUuidApi::class)
object Products : Table("products"), SortableTable {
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
 * The reported bug, end to end: sorting by a `decimal` column produced a first page and then threw
 * on the second, because the cursor carried "11.50" and `DecimalColumnType.valueFromDB` has no
 * branch for a `String`. Price, amount and rating are among the most common things to sort by, so
 * this is what a user hit first.
 *
 * The other three columns were broken the same way and nobody had noticed: an ordinal enum decoded
 * through a `Number` branch that a `String` never matches, a duration through `Duration.parse` on a
 * nanosecond count, and a UUID through a byte array whose `toString` is its identity hash.
 *
 * Paging all the way through and comparing against the same query ordered in one go is the
 * assertion that matters, because it catches a cursor that decodes without throwing but lands in
 * the wrong place.
 */
@OptIn(ExperimentalUuidApi::class)
class CursorRoundTripPagingTest {

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(Products)

            insertProduct(1, "11.50", "00000000-0000-4000-8000-000000000005", Priority.HIGH, 1)
            insertProduct(2, "11.05", "00000000-0000-4000-8000-000000000004", Priority.LOW, 30)
            insertProduct(3, "9.99", "00000000-0000-4000-8000-000000000003", Priority.NORMAL, 365)
            insertProduct(4, "100.00", "00000000-0000-4000-8000-000000000002", Priority.LOW, 7)
            insertProduct(5, "0.01", "00000000-0000-4000-8000-000000000001", Priority.HIGH, 90)
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(Products) }
    }

    @Test
    fun `given a decimal sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("price", Products.price)
    }

    @Test
    fun `given a uuid sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("sku", Products.sku)
    }

    @Test
    fun `given an ordinal enum sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("priority", Products.priority)
    }

    @Test
    fun `given a duration sort column, when paging past the first page, then every row is visited in order`() {
        assertPagingMatchesOrdering("warranty", Products.warranty)
    }

    private fun assertPagingMatchesOrdering(sortName: String, column: Column<*>) {
        val expected = withDatabaseContext {
            Products.selectAll()
                .orderBy(column to SortOrder.ASC, Products.id to SortOrder.ASC)
                .map { it[Products.id] }
        }

        val paged = pageThrough("$sortName,asc")

        assertEquals(expected, paged, "Paging by '$sortName' did not visit the rows in query order")
        assertEquals(expected.size, paged.toSet().size, "Paging by '$sortName' repeated or skipped a row")
    }

    /** Walks every page, two rows at a time, so at least two cursors have to decode. */
    private fun pageThrough(sort: String): List<Int> {
        val pagination = Pagination(paginationConfig { defaultSortDirection = SortDirection.ASC })
        val ids = mutableListOf<Int>()
        var cursor: String? = null

        do {
            val request = pagination.normalizeRequest(
                RawPageRequest(pageSize = "2", cursor = cursor, sorts = listOf(sort))
            )
            val page = withDatabaseContext { Products.selectAll().paginated(pagination, request) }

            ids += page.items.map { it[Products.id] }
            cursor = page.nextCursor
        } while (cursor != null)

        return ids
    }

    private fun insertProduct(id: Int, price: String, sku: String, priority: Priority, warrantyDays: Int) {
        Products.insert {
            it[Products.id] = id
            it[Products.price] = BigDecimal(price)
            it[Products.sku] = Uuid.parse(sku)
            it[Products.priority] = priority
            it[Products.warranty] = warrantyDays.days
        }
    }
}
