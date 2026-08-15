package io.github.gerkiss.kontinue.core

public data class SortSpec(
    val field: String,
    val direction: SortDirection,
    val pivotValue: String? = null
)