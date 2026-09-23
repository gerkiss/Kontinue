package io.github.gerkiss.kontinue.core.utils

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.SortDirection

/**
 * Reads a direction however the client spelled it, and quotes that spelling back when it names
 * no direction at all.
 */
internal fun String.toSortDirection(): SortDirection {
    val spelling = lowercase()

    return SortDirection.entries.firstOrNull { it.value == spelling }
        ?: throw InvalidSortException(
            "Invalid sort direction: '$this' " +
                "(expected: ${SortDirection.entries.joinToString { "'${it.value}'" }})"
        )
}
