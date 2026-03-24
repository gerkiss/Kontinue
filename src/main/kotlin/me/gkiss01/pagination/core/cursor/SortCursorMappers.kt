package me.gkiss01.pagination.core.cursor

import me.gkiss01.pagination.core.SortCursor
import me.gkiss01.pagination.core.SortCursorAnchor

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