package io.github.gerkiss.kontinue.core

/**
 * A [SortPlan] bound to the fields the query's registries expose.
 *
 * The plan itself is names and text: it says what to order by, in what order, and where the cursor
 * points. Binding turns those names into the typed fields a query orders and compares by.
 *
 * @param fields The plan's sorts with the field each one names, in plan order
 */
public data class BoundSortPlan(
    val fields: List<BoundSortField<*>>
)
