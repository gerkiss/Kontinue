package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.suites.CursorRoundTripHarness
import io.github.gerkiss.kontinue.core.suites.CursorRoundTripSuite
import io.github.gerkiss.kontinue.core.suites.PagedQuery
import io.github.gerkiss.kontinue.core.suites.RoundTripPriority
import io.github.gerkiss.kontinue.core.suites.RoundTripProductRow
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pagedQuery
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.datetime.duration
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.uuid.ExperimentalUuidApi

@OptIn(ExperimentalUuidApi::class)
private object RoundTripProducts : Table("round_trip_products"), SortableTable {
    val id = integer("id")
    val price = decimal("price", 10, 2)
    val sku = uuid("sku")
    val priority = enumeration<RoundTripPriority>("priority")
    val warranty = duration("warranty")

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(price)
        field(sku)
        field(priority)
        field(warranty)
    }
}

@OptIn(ExperimentalUuidApi::class)
private class ExposedCursorRoundTripHarness(private val database: Database) : CursorRoundTripHarness {

    override fun create(rows: List<RoundTripProductRow>) {
        transaction(database) {
            SchemaUtils.create(RoundTripProducts)

            rows.forEach { row ->
                RoundTripProducts.insert {
                    it[RoundTripProducts.id] = row.id
                    it[RoundTripProducts.price] = row.price
                    it[RoundTripProducts.sku] = row.sku
                    it[RoundTripProducts.priority] = row.priority
                    it[RoundTripProducts.warranty] = row.warranty
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(RoundTripProducts) }
    }

    override val products: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { RoundTripProducts.selectAll() },
        row = { it[RoundTripProducts.id] }
    )
}

class CursorRoundTripTest : CursorRoundTripSuite() {
    override val harness: CursorRoundTripHarness = ExposedCursorRoundTripHarness(TestDatabase.default)
}

class CursorRoundTripSqliteTest : CursorRoundTripSuite() {
    override val harness: CursorRoundTripHarness = ExposedCursorRoundTripHarness(TestDatabase.sqlite)
}
