package io.github.gerkiss.kontinue.exposed

import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder

/**
 * One term of an ORDER BY clause: an expression, and the direction to sort it by.
 *
 * Exposed's own `orderBy` takes `Pair<Expression<*>, SortOrder>`, which this becomes again at the
 * query boundary through [toExposedOrderBy]. Everything above that boundary works with named parts,
 * because a nullable sort field contributes two terms — its null flag and then the column itself —
 * and `first` / `second` says nothing about which of them is being looked at.
 */
internal data class OrderByEntry(
    val expression: Expression<*>,
    val sortOrder: SortOrder
)

/** Returns these entries in the form [org.jetbrains.exposed.v1.jdbc.Query.orderBy] takes, spread at the call site. */
internal fun List<OrderByEntry>.toExposedOrderBy(): Array<Pair<Expression<*>, SortOrder>> =
    map { it.expression to it.sortOrder }.toTypedArray()
