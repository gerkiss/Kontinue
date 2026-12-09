package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.suites.PagedQuery
import io.github.gerkiss.kontinue.core.suites.RowValueHarness
import io.github.gerkiss.kontinue.core.suites.RowValueScoreRow
import io.github.gerkiss.kontinue.core.suites.RowValueSuite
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

private object RowValueScores : Table("row_value_scores"), SortableTable {
    val id = integer("id")
    val team = varchar("team", 10)
    val score = integer("score").nullable()
    val bonus = integer("bonus").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(team)
        field(score)
        field(bonus)
    }
}

private class ExposedRowValueHarness(private val database: Database) : RowValueHarness {

    override fun create(rows: List<RowValueScoreRow>) {
        transaction(database) {
            SchemaUtils.create(RowValueScores)

            rows.forEach { row ->
                RowValueScores.insert {
                    it[RowValueScores.id] = row.id
                    it[RowValueScores.team] = row.team
                    it[RowValueScores.score] = row.score
                    it[RowValueScores.bonus] = row.bonus
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(RowValueScores) }
    }

    override val scores: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { RowValueScores.selectAll() },
        row = { it[RowValueScores.id] }
    )
}

class RowValueSqliteTest : RowValueSuite() {
    override val harness: RowValueHarness = ExposedRowValueHarness(TestDatabase.sqlite)
}
