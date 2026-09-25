package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.utils.toSortDirection

/**
 * Reads the sort values of a request into the sorts they ask for.
 *
 * Takes every raw value at once rather than one at a time, because a convention is free to put
 * several sorts in a single parameter.
 */
public interface SortParser {
    public fun parse(config: PaginationConfig, rawSorts: List<String>): List<SortSpec>
}

/** Reads `field` and `field,direction`, one sort per value. */
public object DefaultSortParser : SortParser {

    /**
     * A sort value is positional, so blank parts cannot be filtered out before splitting: ",asc"
     * would collapse to a single part and read "asc" as the field name. An entirely blank value is
     * dropped, because an empty query parameter carries no intent, but a value that is present with
     * an empty field name is rejected rather than guessed at. A value carrying more than those two
     * parts is rejected for the same reason: it asks for something the syntax has no room for, and
     * picking one reading of it would be a guess.
     */
    override fun parse(config: PaginationConfig, rawSorts: List<String>): List<SortSpec> =
        rawSorts.mapNotNull { raw ->
            if (raw.isBlank()) return@mapNotNull null

            val parts = raw.split(",").map { it.trim() }
            val field = parts[0]

            if (parts.size > 2) throw InvalidSortException("Sort must be 'field' or 'field,direction', got: '$raw'.")
            if (field.isEmpty()) throw InvalidSortException("Sort field name must not be empty, got: '$raw'.")

            val direction = parts.getOrNull(1)
                ?.toSortDirection()
                ?: config.defaultSortDirection

            SortSpec(field = field, direction = direction)
        }
}
