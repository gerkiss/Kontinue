package me.gkiss01.pagination.core

data class SortSpec(
    val field: String,
    val direction: SortDirection,
    val pivotValue: String? = null
)