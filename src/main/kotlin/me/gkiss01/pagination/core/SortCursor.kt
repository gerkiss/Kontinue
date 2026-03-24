package me.gkiss01.pagination.core

data class SortCursor(
    val version: Int = 1,
    val anchors: List<SortCursorAnchor>
)

data class SortCursorAnchor(
    val field: String,
    val direction: SortDirection,
    val value: String?
)