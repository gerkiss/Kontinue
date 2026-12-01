package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.withSqliteContext
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

private object RowValueScores : Table("row_value_scores"), SortableTable {
    val id = integer("id")
    val team = varchar("team", 10)
    val score = integer("score").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(team)
        field(score)
    }
}

/**
 * Paging end to end in Fast mode on SQLite, a database that seeks on row values, so the bound in
 * front of the cursor's condition is a row value over several sort fields, such as
 * `(team, score, id) >= (?, ?, ?)`. The teams and the scores repeat and four of the eleven rows hold
 * no score, so pages of two end inside groups of equal values, inside the null rows and on the
 * boundary between them.
 */
class RowValuePagingTest {

    @BeforeTest
    fun setup() {
        withSqliteContext {
            SchemaUtils.create(RowValueScores)

            insertScore(1, "red", 3)
            insertScore(2, "blue", null)
            insertScore(3, "red", 1)
            insertScore(4, "blue", 3)
            insertScore(5, "red", null)
            insertScore(6, "blue", 2)
            insertScore(7, "red", null)
            insertScore(8, "blue", 1)
            insertScore(9, "red", 3)
            insertScore(10, "blue", null)
            insertScore(11, "red", 2)
        }
    }

    @AfterTest
    fun teardown() {
        withSqliteContext { SchemaUtils.drop(RowValueScores) }
    }

    // region row value over non-nullable fields

    @Test
    fun `given team ascending and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc")

        assertEquals(listOf(2, 4, 6, 8, 10, 1, 3, 5, 7, 9, 11), ids)
    }

    // endregion

    // region row value with a nullable field

    @Test
    fun `given score ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(2, 5, 7, 10, 3, 8, 6, 11, 1, 4, 9), ids)
    }

    @Test
    fun `given score descending, NULLS_FIRST, the DESC default direction and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.DESC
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
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(2, 10, 8, 6, 4, 5, 7, 3, 11, 1, 9), ids)
    }

    // endregion

    // region bound that stops early

    @Test
    fun `given team then score ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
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
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(2, 10, 4, 6, 8, 5, 7, 1, 9, 11, 3), ids)
    }

    // endregion

    private fun pageThroughIds(pagination: Pagination, vararg sorts: String): List<Int> = pageThrough(
        pagination,
        query = { RowValueScores.selectAll() },
        sorts = sorts.toList(),
        database = TestDatabase.sqlite
    ) { it[RowValueScores.id] }

    private fun insertScore(id: Int, team: String, score: Int?) {
        RowValueScores.insert {
            it[RowValueScores.id] = id
            it[RowValueScores.team] = team
            it[RowValueScores.score] = score
        }
    }
}
