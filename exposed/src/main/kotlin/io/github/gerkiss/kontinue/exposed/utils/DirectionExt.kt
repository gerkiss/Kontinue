package io.github.gerkiss.kontinue.exposed.utils

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.SortOrder

internal fun SortDirection.toSortOrder(): SortOrder = when (this) {
    SortDirection.ASC -> SortOrder.ASC
    SortDirection.DESC -> SortOrder.DESC
}

internal fun SortDirection.toSortOrder(nullSortOrder: NullSortOrder): SortOrder = when (this) {
    SortDirection.ASC -> when (nullSortOrder) {
        NullSortOrder.NULLS_FIRST -> SortOrder.ASC_NULLS_FIRST
        NullSortOrder.NULLS_LAST -> SortOrder.ASC_NULLS_LAST
    }
    SortDirection.DESC -> when (nullSortOrder) {
        NullSortOrder.NULLS_FIRST -> SortOrder.DESC_NULLS_FIRST
        NullSortOrder.NULLS_LAST -> SortOrder.DESC_NULLS_LAST
    }
}
