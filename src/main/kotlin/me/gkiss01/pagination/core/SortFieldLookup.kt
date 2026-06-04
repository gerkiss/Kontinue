package me.gkiss01.pagination.core

internal data class SortFieldLookup(
    val normalizedSorts: List<SortSpec>,
    val resolvedFields: List<ResolvedSortField<*>>
) {
    val appliedSorts: List<SortSpec> get() = resolvedFields.map { it.sort }
    val ignoredSorts: List<SortSpec> get() = normalizedSorts - appliedSorts.toSet()
}