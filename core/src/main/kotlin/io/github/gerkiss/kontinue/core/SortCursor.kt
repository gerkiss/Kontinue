package io.github.gerkiss.kontinue.core

/**
 * The ordering a page ended on, as anchors the next page continues from.
 *
 * [version] identifies the shape of the cursor this instance was built with. It is stamped from
 * [PaginationConfig.cursorVersion] when the cursor is built, and checked against that same setting
 * when a token comes back in: a cursor carrying any other version is rejected as invalid. Raising
 * `cursorVersion` is therefore how a deployment retires the tokens it handed out before a change
 * that made them unreadable, such as a different anchor set or value encoding.
 */
public data class SortCursor(
    val version: Int = 1,
    val anchors: List<SortCursorAnchor>
)

public data class SortCursorAnchor(
    val field: String,
    val direction: SortDirection,
    val value: String?
)
