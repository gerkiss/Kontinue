package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.suites.NullableScoreRow
import io.github.gerkiss.kontinue.core.suites.NullableSortHarness
import io.github.gerkiss.kontinue.core.suites.NullableSortSuite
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

private object NullableScores : Table("nullable_scores"), SortableTable {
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

private class ExposedNullableSortHarness(private val database: Database) : NullableSortHarness {

    override fun create(rows: List<NullableScoreRow>) {
        transaction(database) {
            SchemaUtils.create(NullableScores)

            rows.forEach { row ->
                NullableScores.insert {
                    it[NullableScores.id] = row.id
                    it[NullableScores.team] = row.team
                    it[NullableScores.score] = row.score
                    it[NullableScores.bonus] = row.bonus
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(NullableScores) }
    }

    override val scores: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { NullableScores.selectAll() },
        row = { it[NullableScores.id] }
    )
}

class NullableSortTest : NullableSortSuite() {
    override val harness: NullableSortHarness = ExposedNullableSortHarness(TestDatabase.default)
}
