package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Case
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.intLiteral
import org.jetbrains.exposed.v1.core.isNull

/**
 * Builds the [NullFlagSpec] that both the ORDER BY and the WHERE clause of a nullable sort field
 * are built from. They have to agree, so they are built from the same place.
 */
internal interface NullFlagSpecBuilder {
    fun build(
        column: Column<*>,
        sortOrder: NullSortOrder,
        pivotValue: Any?
    ): NullFlagSpec
}

/**
 * Flags a null with 1 and a value with 0, and sorts the flag ascending for
 * [NullSortOrder.NULLS_LAST] and descending for [NullSortOrder.NULLS_FIRST]. The pivot's flag is 1
 * when the pivot value is null and 0 otherwise.
 */
internal object DefaultNullFlagSpecBuilder : NullFlagSpecBuilder {

    override fun build(
        column: Column<*>,
        sortOrder: NullSortOrder,
        pivotValue: Any?
    ): NullFlagSpec {
        val expression = Case()
            .When(column.isNull(), buildPivotExpression(null))
            .Else(buildPivotExpression(Unit))

        val sortDirection = when (sortOrder) {
            NullSortOrder.NULLS_LAST -> SortDirection.ASC
            NullSortOrder.NULLS_FIRST -> SortDirection.DESC
        }

        return NullFlagSpec(
            expression = expression,
            direction = sortDirection,
            pivotExpression = buildPivotExpression(pivotValue)
        )
    }

    private fun buildPivotExpression(value: Any?): Expression<Int> =
        if (value == null) intLiteral(1) else intLiteral(0)
}
