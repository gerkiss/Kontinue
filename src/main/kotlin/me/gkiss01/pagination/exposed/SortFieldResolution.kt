package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortSpec

internal data class SortFieldResolution(
    val normalizedSorts: List<SortSpec>,
    val resolvedSorts: List<ResolvedSortSpec<*>>
) {
    val appliedSorts: List<SortSpec> get() = resolvedSorts.map { it.sort }
    val ignoredSorts: List<SortSpec> get() = normalizedSorts - appliedSorts.toSet()
}