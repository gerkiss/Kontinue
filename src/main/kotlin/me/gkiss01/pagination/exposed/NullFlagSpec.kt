package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortDirection
import org.jetbrains.exposed.v1.core.Expression

internal data class NullFlagSpec(
    val expression: Expression<Int>,
    val direction: SortDirection,
    val pivotExpression: Expression<Int>
)

internal fun NullFlagSpec.toNullFlagComponent(): NullFlagComponent =
    NullFlagComponent(expression, direction, pivotExpression)