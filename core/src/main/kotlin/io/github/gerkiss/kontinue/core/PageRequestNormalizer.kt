package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.utils.toSortDirection

public interface PageRequestNormalizer {
    public fun normalize(request: RawPageRequest): PageRequest
}

internal class DefaultPageRequestNormalizer(
    val config: PaginationConfig,
    val cursorSerializer: SortCursorSerializer
) : PageRequestNormalizer {

    override fun normalize(request: RawPageRequest): PageRequest {
        val pageSize = parsePageSize(request.pageSize)
        val deduplicated = applyDuplicateSortPolicy(parseSorts(request.sorts))
        val cursor = parseCursor(request.cursor)

        return PageRequest(
            pageSize = pageSize,
            sorts = deduplicated.kept,
            cursor = cursor,
            duplicateSorts = deduplicated.duplicates
        )
    }

    private fun parsePageSize(raw: String?): Int {
        val pageSize = when {
            raw == null -> config.defaultPageSize ?: config.maxPageSize
            else -> raw.toIntOrNull() ?: throw InvalidPageSizeException("pageSize must be a valid integer, got: '$raw'")
        }

        val minimum = if (config.unlimitedPageSizePolicy == UnlimitedPageSizePolicy.ALLOW) 0 else 1

        if (pageSize < minimum) {
            throw InvalidPageSizeException("pageSize must be >= $minimum, got: $pageSize")
        }

        return pageSize.coerceAtMost(config.maxPageSize)
    }

    /**
     * A cursor is only readable by the configuration that issued it, so a token whose version does
     * not match [PaginationConfig.cursorVersion] is rejected outright rather than decoded: its
     * anchors were written under rules this configuration no longer follows.
     */
    private fun parseCursor(raw: String?): SortCursor? {
        val token = raw?.takeIf { it.isNotBlank() } ?: return null
        val cursor = cursorSerializer.deserialize(token)
            ?: throw InvalidCursorException("Cursor is invalid or malformed")

        if (cursor.version != config.cursorVersion) {
            throw InvalidCursorException(
                "Cursor version ${cursor.version} is no longer supported, expected ${config.cursorVersion}"
            )
        }

        return cursor
    }

    /**
     * A sort token is positional ("field" or "field,direction"), so blank parts cannot be filtered
     * out before splitting: ",asc" would collapse to a single part and read "asc" as the field name.
     * An entirely blank token is dropped, because an empty query parameter carries no intent, but a
     * token that is present with an empty field name is rejected rather than guessed at. A token
     * carrying more than those two parts is rejected for the same reason: it asks for something the
     * syntax has no room for, and picking one reading of it would be a guess.
     */
    private fun parseSorts(rawSorts: List<String>): List<SortSpec> = rawSorts.mapNotNull { raw ->
        if (raw.isBlank()) return@mapNotNull null

        val parts = raw.split(",").map { it.trim() }
        val field = parts[0]

        if (parts.size > 2) throw InvalidSortException("Sort must be 'field' or 'field,direction', got: '$raw'")
        if (field.isEmpty()) throw InvalidSortException("Sort field name must not be empty, got: '$raw'")

        val direction = parts.getOrNull(1)
            ?.toSortDirection()
            ?: config.defaultSortDirection

        SortSpec(field = field, direction = direction)
    }

    /** The sorts that name each field once, and the ones a policy discarded to get there. */
    private data class DeduplicatedSorts(
        val kept: List<SortSpec>,
        val duplicates: List<SortSpec>
    )

    private fun applyDuplicateSortPolicy(sorts: List<SortSpec>): DeduplicatedSorts =
        when (config.duplicateSortPolicy) {
            DuplicateSortPolicy.ERROR -> {
                val seen = HashSet<String>(sorts.size)
                val dup = sorts.firstOrNull { !seen.add(it.field) }?.field
                if (dup != null) throw InvalidSortException("Duplicate sort field: '$dup'")
                DeduplicatedSorts(kept = sorts, duplicates = emptyList())
            }

            DuplicateSortPolicy.FIRST_WINS -> {
                val seen = HashSet<String>(sorts.size)
                val (kept, duplicates) = sorts.partition { seen.add(it.field) }
                DeduplicatedSorts(kept = kept, duplicates = duplicates)
            }

            DuplicateSortPolicy.LAST_WINS -> {
                val seen = HashSet<String>(sorts.size)
                val (kept, duplicates) = sorts.reversed().partition { seen.add(it.field) }
                DeduplicatedSorts(kept = kept.reversed(), duplicates = duplicates.reversed())
            }
        }

}