package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.*

internal interface NullFlagSpecBuilder {
    fun build(
        column: Column<*>,
        sortOrder: NullSortOrder,
        pivotValue: Any?
    ): NullFlagSpec
}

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