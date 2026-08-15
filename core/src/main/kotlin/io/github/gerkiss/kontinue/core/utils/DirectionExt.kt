package io.github.gerkiss.kontinue.core.utils

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.SortDirection

internal fun String.toSortDirection(): SortDirection =
    SortDirection.entries.firstOrNull { it.value == this }
        ?: throw InvalidSortException("Invalid sort direction: '$this' (expected: ${SortDirection.entries.joinToString { "'${it.value}'" }})")