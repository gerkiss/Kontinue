package me.gkiss01.pagination.core.cursor

import kotlinx.serialization.Serializable
import me.gkiss01.pagination.core.SortDirection

@Serializable
internal data class SortCursorDto(
    val version: Int = 1,
    val anchors: List<SortCursorAnchorDto>
)

@Serializable
internal data class SortCursorAnchorDto(
    val field: String,
    val direction: SortDirection,
    val value: String?
)