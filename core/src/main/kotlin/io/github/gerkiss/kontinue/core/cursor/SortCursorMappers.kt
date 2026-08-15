package io.github.gerkiss.kontinue.core.cursor

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorAnchor

internal fun SortCursor.toSortCursorDto() = SortCursorDto(
    version = version,
    anchors = anchors.map { it.toSortCursorAnchorDto() }
)

private fun SortCursorAnchor.toSortCursorAnchorDto() = SortCursorAnchorDto(
    field = field,
    direction = direction,
    value = value
)

internal fun SortCursorDto.toSortCursor() = SortCursor(
    version = version,
    anchors = anchors.map { it.toSortCursorAnchor() }
)

private fun SortCursorAnchorDto.toSortCursorAnchor() = SortCursorAnchor(
    field = field,
    direction = direction,
    value = value
)