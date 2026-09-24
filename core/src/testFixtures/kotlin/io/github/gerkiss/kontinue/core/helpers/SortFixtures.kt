package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortCursorAnchor
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortSpec

fun sort(
    field: String,
    direction: SortDirection = SortDirection.ASC,
    pivotValue: String? = null
): SortSpec = SortSpec(field = field, direction = direction, pivotValue = pivotValue)

fun anchor(
    field: String,
    direction: SortDirection = SortDirection.ASC,
    value: String? = null
): SortCursorAnchor = SortCursorAnchor(field = field, direction = direction, value = value)
