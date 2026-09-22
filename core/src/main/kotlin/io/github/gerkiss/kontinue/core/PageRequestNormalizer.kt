package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.utils.toSortDirection

public interface PageRequestNormalizer {
    public fun normalize(request: RawPageRequest): PageRequest
}

internal class DefaultPageRequestNormalizer(
    val config: PaginationConfig,
    val cursorSerializer: SortCursorSerializer
) : PageRequestNormalizer {

    override fun normalize(request: RawPageRequest): PageRequest = PageRequest(
        pageSize = parsePageSize(request.pageSize),
        sorts = applyDuplicateSortPolicy(parseSorts(request.sorts)),
        cursor = parseCursor(request.cursor)
    )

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
     * token that is present with an empty field name is rejected rather than guessed at.
     */
    private fun parseSorts(rawSorts: List<String>): List<SortSpec> = rawSorts.mapNotNull { raw ->
        if (raw.isBlank()) return@mapNotNull null

        val parts = raw.split(",").map { it.trim() }
        val field = parts[0]

        if (field.isEmpty()) throw InvalidSortException("Sort field name must not be empty, got: '$raw'")

        val direction = parts.getOrNull(1)
            ?.lowercase()
            ?.toSortDirection()
            ?: config.defaultSortDirection

        SortSpec(field = field, direction = direction)
    }

    /**
     * Note that what the non-ERROR policies drop here is not reported anywhere: it appears in
     * neither [PageMetadata.removedSorts] nor [PageMetadata.ignoredSorts]. So a client sending
     * "title,asc" and "title,desc" is told that "title,asc" was applied, but never that its second
     * sort was discarded. Surfacing it would mean carrying the dropped sorts all the way to the
     * query layer, which is not worth the coupling for an advisory field.
     */
    private fun applyDuplicateSortPolicy(sorts: List<SortSpec>): List<SortSpec> {
        if (sorts.isEmpty()) return emptyList()

        return when (config.duplicateSortPolicy) {
            DuplicateSortPolicy.ERROR -> {
                val seen = HashSet<String>(sorts.size)
                val dup = sorts.firstOrNull { !seen.add(it.field) }?.field
                if (dup != null) throw InvalidSortException("Duplicate sort field: '$dup'")
                sorts
            }

            DuplicateSortPolicy.FIRST_WINS -> {
                val seen = HashSet<String>(sorts.size)
                sorts.filter { seen.add(it.field) }
            }

            DuplicateSortPolicy.LAST_WINS -> {
                val lastIndexByField = HashMap<String, Int>(sorts.size)
                for (i in sorts.indices) lastIndexByField[sorts[i].field] = i
                sorts.filterIndexed { i, s -> lastIndexByField[s.field] == i }
            }
        }
    }

}