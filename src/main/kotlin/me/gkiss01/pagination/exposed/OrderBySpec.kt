package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortFieldLookup
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder

internal data class OrderBySpec(
    val lookup: SortFieldLookup,
    val orderBy: List<Pair<Expression<*>, SortOrder>>,
    val nullFlagSpecBuilder: NullFlagSpecBuilder
)