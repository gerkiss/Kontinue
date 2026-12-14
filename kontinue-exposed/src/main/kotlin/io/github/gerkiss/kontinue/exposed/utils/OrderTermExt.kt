package io.github.gerkiss.kontinue.exposed.utils

import io.github.gerkiss.kontinue.core.OrderTerm
import io.github.gerkiss.kontinue.exposed.column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder

/** Returns these terms in the form `Query.orderBy` takes, spread at the call site. */
internal fun List<OrderTerm>.toExposedOrderBy(): Array<Pair<Expression<*>, SortOrder>> =
    map { it.toExposedOrderBy() }.toTypedArray()

/** Returns this term as its column and the sort order that also places its null rows, when it has any. */
internal fun OrderTerm.toExposedOrderBy(): Pair<Expression<*>, SortOrder> {
    val placement = nulls
    val sortOrder = if (placement == null) direction.toSortOrder() else direction.toSortOrder(placement)

    return field.column to sortOrder
}
