package io.github.gerkiss.kontinue.core

public data class SortCursor(
    val version: Int = 1,
    val anchors: List<SortCursorAnchor>
)

public data class SortCursorAnchor(
    val field: String,
    val direction: SortDirection,
    val value: String?
)