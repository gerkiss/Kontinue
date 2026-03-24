package me.gkiss01.pagination.core

data class Page<T>(
    val items: List<T>,
    val nextCursor: String?,
    val metadata: PageMetadata
)

data class PageMetadata(
    val removedSorts: List<SortSpec>,
    val addedSorts: List<SortSpec>,
    val appliedSorts: List<SortSpec>,
    val ignoredSorts: List<SortSpec>
)