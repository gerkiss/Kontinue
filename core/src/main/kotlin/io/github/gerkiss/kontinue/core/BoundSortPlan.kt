package io.github.gerkiss.kontinue.core

/**
 * A [SortPlan] bound to the fields the query's registries actually expose.
 *
 * The plan itself is names and text: it says what to order by, in what order, and where the cursor
 * points. Binding is what turns those names into typed fields, and it is where a name no registry
 * knows is either rejected or dropped, see [PaginationConfig.unsupportedSortFieldPolicy].
 *
 * @param normalizedSorts The plan's sorts in plan order, including the ones that did not bind
 * @param fields The sorts that bound to a registered field, in plan order
 * @param ignoredSorts The sorts that did not bind, dropped because the policy allows it
 */
public data class BoundSortPlan(
    val normalizedSorts: List<SortSpec>,
    val fields: List<BoundSortField<*>>,
    val ignoredSorts: List<SortSpec>
) {
    /** The sorts that reached the ORDER BY clause, in plan order. */
    val appliedSorts: List<SortSpec> get() = fields.map { it.sort }
}
