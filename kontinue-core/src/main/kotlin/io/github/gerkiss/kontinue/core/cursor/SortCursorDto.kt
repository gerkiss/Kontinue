package io.github.gerkiss.kontinue.core.cursor

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortDirection
import kotlinx.serialization.Serializable

/**
 * The JSON inside a cursor token. The wire format is stated here, apart from [SortCursor], and a
 * direction travels as its [SortDirection.value].
 */
@Serializable
internal data class SortCursorDto(
    val version: Int,
    val anchors: List<SortCursorAnchorDto>
)

/** One anchor of a [SortCursorDto]. */
@Serializable
internal data class SortCursorAnchorDto(
    val field: String,
    val direction: String,
    val value: String?
)
