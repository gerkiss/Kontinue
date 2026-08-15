package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldLookup
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder

internal data class OrderBySpec(
    val lookup: SortFieldLookup,
    val orderBy: List<Pair<Expression<*>, SortOrder>>,
    val nullFlagSpecBuilder: NullFlagSpecBuilder
)