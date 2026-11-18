package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.utils.toSortDirection

/**
 * Reads the sort values of a request into the sorts they ask for.
 *
 * Takes every raw value at once rather than one at a time, because a convention is free to put
 * several sorts in a single parameter.
 */
public interface SortParser {

    /**
     * Returns the sorts [rawSorts] ask for, in the order they appear.
     *
     * @param config Supplies the direction for a sort that names none
     * @param rawSorts The sort values as the client wrote them, in the order they arrived
     * @throws InvalidSortException if a value cannot be read as a sort
     */
    public fun parse(config: PaginationConfig, rawSorts: List<String>): List<SortSpec>
}

/**
 * Reads `field` and `field,direction`, one sort per value, in the order the values arrived.
 *
 * The direction is `asc` or `desc` in any letter case, and [PaginationConfig.defaultSortDirection]
 * when the value names none. A blank value is dropped. A value with an empty field name, with more
 * than two comma-separated parts, or with a direction that is neither, is rejected with an
 * [InvalidSortException].
 */
public object DefaultSortParser : SortParser {

    /**
     * A sort value is positional, so blank parts cannot be filtered out before splitting: ",asc"
     * would collapse to a single part and read "asc" as the field name. An entirely blank value
     * carries no intent, so it is dropped; an empty field name or extra parts ask for something the
     * syntax has no room for, and picking one reading of them would be a guess.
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
