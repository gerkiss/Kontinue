package me.gkiss01.pagination.core

public data class ResolvedSortField<T : Comparable<T>>(
    val sort: SortSpec,
    val field: SortField<T>
) {
    val pivotValue: T? get() = this.field.decodeValue(sort.pivotValue)
}