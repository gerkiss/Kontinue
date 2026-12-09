package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.suites.PageContractBookRow
import io.github.gerkiss.kontinue.core.suites.PageContractHarness
import io.github.gerkiss.kontinue.core.suites.PageContractSuite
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

private object PageContractBooks : Table("page_contract_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val score = double("score").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
        field(score)
    }
}

private class ExposedPageContractHarness(private val database: Database) : PageContractHarness {

    override fun create(rows: List<PageContractBookRow>) {
        transaction(database) {
            SchemaUtils.create(PageContractBooks)

            rows.forEach { row ->
                PageContractBooks.insert {
                    it[PageContractBooks.id] = row.id
                    it[PageContractBooks.title] = row.title
                    it[PageContractBooks.score] = row.score
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(PageContractBooks) }
    }

    override val books: PagedQuery<PageContractBookRow> = pagedQuery(
        database = database,
        query = { PageContractBooks.selectAll() },
        row = { PageContractBookRow(it[PageContractBooks.id], it[PageContractBooks.title], it[PageContractBooks.score]) }
    )
}

class PageContractTest : PageContractSuite() {
    override val harness: PageContractHarness = ExposedPageContractHarness(TestDatabase.default)
}
