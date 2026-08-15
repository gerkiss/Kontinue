package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Expression

internal data class NullFlagSpec(
    val expression: Expression<Int>,
    val direction: SortDirection,
    val pivotExpression: Expression<Int>
)