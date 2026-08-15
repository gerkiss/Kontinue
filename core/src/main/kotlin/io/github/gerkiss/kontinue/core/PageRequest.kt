package io.github.gerkiss.kontinue.core

public data class PageRequest(
    val pageSize: Int,
    val normalizedSorts: List<SortSpec>,
    val removedSorts: List<SortSpec>,
    val addedSorts: List<SortSpec>
)