package io.github.gerkiss.kontinue.core

internal class PageRequestNormalizer(
    val config: PaginationConfig,
    val sortParser: SortParser,
    val cursorSerializer: SortCursorSerializer
) {

    fun normalize(request: RawPageRequest): PageRequest {
        val pageSize = parsePageSize(request.pageSize)
        val parsed = sortParser.parse(config, request.sorts)
        val deduplicated = applyDuplicateSortPolicy(parsed)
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