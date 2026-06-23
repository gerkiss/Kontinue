package me.gkiss01.pagination.exposed.utils

import me.gkiss01.pagination.core.SortDirection
import org.jetbrains.exposed.v1.core.SortOrder

internal fun SortDirection.toSortOrder(): SortOrder = when (this) {
    SortDirection.ASC -> SortOrder.ASC
    SortDirection.DESC -> SortOrder.DESC
}