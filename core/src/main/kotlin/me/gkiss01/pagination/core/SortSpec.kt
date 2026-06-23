package me.gkiss01.pagination.core

public data class SortSpec(
    val field: String,
    val direction: SortDirection,
    val pivotValue: String? = null
)