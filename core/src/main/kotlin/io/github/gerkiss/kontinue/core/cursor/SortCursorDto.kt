package io.github.gerkiss.kontinue.core.cursor

import kotlinx.serialization.Serializable

@Serializable
internal data class SortCursorDto(
    val version: Int = 1,
    val anchors: List<SortCursorAnchorDto>
)

@Serializable
internal data class SortCursorAnchorDto(
    val field: String,
    val direction: String,
    val value: String?
)
