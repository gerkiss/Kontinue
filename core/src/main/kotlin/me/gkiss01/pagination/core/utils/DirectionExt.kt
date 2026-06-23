package me.gkiss01.pagination.core.utils

import me.gkiss01.pagination.core.InvalidSortException
import me.gkiss01.pagination.core.SortDirection

internal fun String.toSortDirection(): SortDirection =
    SortDirection.entries.firstOrNull { it.value == this }
        ?: throw InvalidSortException("Invalid sort direction: '$this' (expected: ${SortDirection.entries.joinToString { "'${it.value}'" }})")