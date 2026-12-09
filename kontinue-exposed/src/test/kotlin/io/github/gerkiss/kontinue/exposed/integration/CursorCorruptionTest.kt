package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.suites.CorruptionBookRow
import io.github.gerkiss.kontinue.core.suites.CursorCorruptionHarness
import io.github.gerkiss.kontinue.core.suites.CursorCorruptionSuite
import io.github.gerkiss.kontinue.core.suites.PagedQuery
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pagedQuery
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

private object CorruptionBooks : Table("corruption_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val score = double("score").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
        field(score)
    }
}

private class ExposedCursorCorruptionHarness(private val database: Database) : CursorCorruptionHarness {

    override fun create(rows: List<CorruptionBookRow>) {
        transaction(database) {
            SchemaUtils.create(CorruptionBooks)

            rows.forEach { row ->
                CorruptionBooks.insert {
                    it[CorruptionBooks.id] = row.id
                    it[CorruptionBooks.title] = row.title
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(CorruptionBooks) }
    }

    override val titles: PagedQuery<String> = pagedQuery(
        database = database,
        query = { CorruptionBooks.selectAll() },
        row = { it[CorruptionBooks.title] }
    )
}

class CursorCorruptionTest : CursorCorruptionSuite() {
    override val harness: CursorCorruptionHarness = ExposedCursorCorruptionHarness(TestDatabase.default)
}
