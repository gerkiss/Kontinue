package io.github.gerkiss.kontinue.core

public data class SortCursor(
    // TODO Nothing validates this yet: a token carrying a future version decodes as if it were ours.
    //  Decide before 1.0 whether an unknown version is an invalid cursor or is tolerated.
    val version: Int = 1,
    val anchors: List<SortCursorAnchor>
)

public data class SortCursorAnchor(
    val field: String,
    val direction: SortDirection,
    val value: String?
)