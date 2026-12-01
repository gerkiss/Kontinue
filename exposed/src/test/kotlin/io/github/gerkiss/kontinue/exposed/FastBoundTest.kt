package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyBoundInOrder
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.assertComparison
import io.github.gerkiss.kontinue.exposed.helpers.assertRowComparison
import io.github.gerkiss.kontinue.exposed.helpers.withH2Context
import io.github.gerkiss.kontinue.exposed.helpers.withSqliteContext
import org.jetbrains.exposed.v1.core.GreaterEqOp
import org.jetbrains.exposed.v1.core.LessEqOp
import org.jetbrains.exposed.v1.core.Table
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private object FastBoundTable : Table("fast_bound_table") {
    val id = integer("id")
    val status = varchar("status", 1)
    val score = double("score").nullable()
}

class FastBoundTest {

    // region fields the bound covers

    @Test
    fun `given no fields, when bounded, then there is no bound`() {
        val bound = FastBound.over(emptyList(), NullSortOrder.NULLS_LAST)

        assertNull(bound)
    }

    @Test
    fun `given two fields in one direction, when bounded, then the bound covers both`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(status, id), NullSortOrder.NULLS_LAST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status, id)
    }

    @Test
    fun `given two fields in different directions, when bounded, then the bound covers only the first`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.DESC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(status, id), NullSortOrder.NULLS_LAST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    @Test
    fun `given a field in another direction between two fields in one direction, when bounded, then the bound stops before it`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(FastBoundTable.score)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(status, score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    @Test
    fun `given a nullable first field with non-null pivot and NULLS_FIRST, when bounded, then the bound covers both`() {
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(FastBoundTable.score)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(score, id)
    }

    @Test
    fun `given a nullable first field with null pivot and NULLS_FIRST, when bounded, then there is no bound`() {
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = null),
            field = sortField(FastBoundTable.score)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(score, id), NullSortOrder.NULLS_FIRST)

        assertNull(bound)
    }

    @Test
    fun `given a nullable first field with non-null pivot and NULLS_LAST, when bounded, then there is no bound`() {
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(FastBoundTable.score)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(score, id), NullSortOrder.NULLS_LAST)

        assertNull(bound)
    }

    @Test
    fun `given a nullable second field with non-null pivot and NULLS_FIRST, when bounded, then the bound covers all three`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(FastBoundTable.score)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(status, score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status, score, id)
    }

    @Test
    fun `given a nullable second field with null pivot and NULLS_FIRST, when bounded, then the bound stops before it`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = null),
            field = sortField(FastBoundTable.score)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(status, score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    @Test
    fun `given a nullable second field with non-null pivot and NULLS_LAST, when bounded, then the bound stops before it`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(FastBoundTable.score)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )

        val bound = FastBound.over(listOf(status, score, id), NullSortOrder.NULLS_LAST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    // endregion

    // region comparison of one field

    @Test
    fun `given one ascending field, when compared, then column is greater than or equal to pivot`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val bound = assertNotNull(FastBound.over(listOf(status), NullSortOrder.NULLS_LAST))

        val comparison = bound.comparison(rowValues = true)

        assertComparison<GreaterEqOp>(FastBoundTable.status, "B", comparison)
    }

    @Test
    fun `given one descending field, when compared, then column is less than or equal to pivot`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.DESC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val bound = assertNotNull(FastBound.over(listOf(status), NullSortOrder.NULLS_LAST))

        val comparison = bound.comparison(rowValues = true)

        assertComparison<LessEqOp>(FastBoundTable.status, "B", comparison)
    }

    // endregion

    // region comparison of several fields

    @Test
    fun `given two ascending fields and row values, when compared, then row of columns is greater than or equal to row of pivots`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )
        val bound = assertNotNull(FastBound.over(listOf(status, id), NullSortOrder.NULLS_LAST))

        val comparison = bound.comparison(rowValues = true)

        assertRowComparison<GreaterEqOp>(listOf(FastBoundTable.status, FastBoundTable.id), listOf("B", 7), comparison)
    }

    @Test
    fun `given two descending fields and row values, when compared, then row of columns is less than or equal to row of pivots`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.DESC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.DESC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )
        val bound = assertNotNull(FastBound.over(listOf(status, id), NullSortOrder.NULLS_LAST))

        val comparison = bound.comparison(rowValues = true)

        assertRowComparison<LessEqOp>(listOf(FastBoundTable.status, FastBoundTable.id), listOf("B", 7), comparison)
    }

    @Test
    fun `given two ascending fields without row values, when compared, then only the first column is compared`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )
        val bound = assertNotNull(FastBound.over(listOf(status, id), NullSortOrder.NULLS_LAST))

        val comparison = bound.comparison(rowValues = false)

        assertComparison<GreaterEqOp>(FastBoundTable.status, "B", comparison)
    }

    // endregion

    // region rendered per dialect

    @Test
    fun `given two fields on H2, when rendered, then only the first column is compared`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )
        val bound = assertNotNull(FastBound.over(listOf(status, id), NullSortOrder.NULLS_LAST))

        val rendered = withH2Context { bound.toString() }

        assertEquals("FAST_BOUND_TABLE.STATUS >= 'B'", rendered)
    }

    @Test
    fun `given two fields on SQLite, when rendered, then the row values are compared`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = sortField(FastBoundTable.status)
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = sortField(FastBoundTable.id)
        )
        val bound = assertNotNull(FastBound.over(listOf(status, id), NullSortOrder.NULLS_LAST))

        val rendered = withSqliteContext { bound.toString() }

        assertEquals("(fast_bound_table.status, fast_bound_table.id) >= ('B', 7)", rendered)
    }

    // endregion
}
