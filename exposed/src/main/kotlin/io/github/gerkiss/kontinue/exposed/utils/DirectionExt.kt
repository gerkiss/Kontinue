package io.github.gerkiss.kontinue.exposed.utils

import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.SortOrder

internal fun SortDirection.toSortOrder(): SortOrder = when (this) {
    SortDirection.ASC -> SortOrder.ASC
    SortDirection.DESC -> SortOrder.DESC
}
