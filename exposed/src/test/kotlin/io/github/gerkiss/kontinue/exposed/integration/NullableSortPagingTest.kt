package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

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

/**
 * Paging by a nullable field end to end, in every placement of its null rows, both predicate modes
 * and both tie-breaker directions: on its own, after another field and before a second nullable
 * field. The scores repeat and four of the eleven rows hold null, so pages of two end on a value,
 * inside the null rows and on the boundary between them.
 */
class NullableSortPagingTest {

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(NullableScores)

            insertScore(1, "red", 3, 5)
            insertScore(2, "blue", null, 4)
            insertScore(3, "red", 1, null)
            insertScore(4, "blue", 3, null)
            insertScore(5, "red", null, null)
            insertScore(6, "blue", 2, 4)
            insertScore(7, "red", null, 4)
            insertScore(8, "blue", 1, 5)
            insertScore(9, "red", 3, 4)
            insertScore(10, "blue", null, null)
            insertScore(11, "red", 2, 5)
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(NullableScores) }
    }

    // region score, normal mode

    @Test
    fun `given score ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(3, 8, 6, 11, 1, 4, 9, 2, 5, 7, 10), ids)
    }

    @Test
    fun `given score ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(2, 5, 7, 10, 3, 8, 6, 11, 1, 4, 9), ids)
    }

    @Test
    fun `given score descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(1, 4, 9, 6, 11, 3, 8, 2, 5, 7, 10), ids)
    }

    @Test
    fun `given score descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(2, 5, 7, 10, 1, 4, 9, 6, 11, 3, 8), ids)
    }

    // endregion

    // region score, fast mode

    @Test
    fun `given score ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(3, 8, 6, 11, 1, 4, 9, 2, 5, 7, 10), ids)
    }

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
    fun `given score descending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(1, 4, 9, 6, 11, 3, 8, 2, 5, 7, 10), ids)
    }

    @Test
    fun `given score descending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc")

        assertEquals(listOf(2, 5, 7, 10, 1, 4, 9, 6, 11, 3, 8), ids)
    }

    // endregion

    // region team then score, normal mode

    @Test
    fun `given team then score ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(8, 6, 4, 2, 10, 3, 11, 1, 9, 5, 7), ids)
    }

    @Test
    fun `given team then score ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,asc")

        assertEquals(listOf(2, 10, 8, 6, 4, 5, 7, 3, 11, 1, 9), ids)
    }

    @Test
    fun `given team then score descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(4, 6, 8, 2, 10, 1, 9, 11, 3, 5, 7), ids)
    }

    @Test
    fun `given team then score descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(2, 10, 4, 6, 8, 5, 7, 1, 9, 11, 3), ids)
    }

    // endregion

    // region team then score, fast mode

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

    @Test
    fun `given team then score descending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "team,asc", "score,desc")

        assertEquals(listOf(4, 6, 8, 2, 10, 1, 9, 11, 3, 5, 7), ids)
    }

    @Test
    fun `given team then score descending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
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

    // region score then bonus, normal mode

    @Test
    fun `given score then bonus ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(8, 3, 6, 11, 9, 1, 4, 2, 7, 5, 10), ids)
    }

    @Test
    fun `given score then bonus ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(5, 10, 2, 7, 3, 8, 6, 11, 4, 9, 1), ids)
    }

    @Test
    fun `given score then bonus descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", "bonus,desc")

        assertEquals(listOf(1, 9, 4, 11, 6, 8, 3, 2, 7, 5, 10), ids)
    }

    @Test
    fun `given score then bonus descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", "bonus,desc")

        assertEquals(listOf(5, 10, 2, 7, 4, 1, 9, 11, 6, 3, 8), ids)
    }

    // endregion

    // region score then bonus, fast mode

    @Test
    fun `given score then bonus ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(8, 3, 6, 11, 9, 1, 4, 2, 7, 5, 10), ids)
    }

    @Test
    fun `given score then bonus ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc", "bonus,asc")

        assertEquals(listOf(5, 10, 2, 7, 3, 8, 6, 11, 4, 9, 1), ids)
    }

    // endregion

    // region tie-breaker direction

    @Test
    fun `given score ascending, NULLS_LAST and the DESC default direction, when paged through, then ties are visited by id descending`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.DESC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(8, 3, 11, 6, 9, 4, 1, 10, 7, 5, 2), ids)
    }

    @Test
    fun `given score ascending, NULLS_FIRST and the DESC default direction, when paged through, then ties are visited by id descending`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.DESC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,asc")

        assertEquals(listOf(10, 7, 5, 2, 8, 3, 11, 6, 9, 4, 1), ids)
    }

    // endregion

    // region page ending on the null boundary

    /** Seven rows hold a score, so a page of seven ends on the last value and the next one holds only nulls. */
    @Test
    fun `given score descending, NULLS_LAST and a page ending on the last value, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            defaultSortDirection = SortDirection.ASC
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)

        val ids = pageThroughIds(pagination, "score,desc", pageSize = 7)

        assertEquals(listOf(1, 4, 9, 6, 11, 3, 8, 2, 5, 7, 10), ids)
    }

    // endregion

    private fun pageThroughIds(pagination: Pagination, vararg sorts: String, pageSize: Int = 2): List<Int> = pageThrough(
        pagination,
        query = { NullableScores.selectAll() },
        pageSize = pageSize,
        sorts = sorts.toList()
    ) { it[NullableScores.id] }

    private fun insertScore(id: Int, team: String, score: Int?, bonus: Int?) {
        NullableScores.insert {
            it[NullableScores.id] = id
            it[NullableScores.team] = team
            it[NullableScores.score] = score
            it[NullableScores.bonus] = bonus
        }
    }
}
