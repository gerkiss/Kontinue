package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.utils.toSortDirection

public interface PageRequestNormalizer {
    public fun normalize(request: RawPageRequest): PageRequest
}

internal class DefaultPageRequestNormalizer(
    val config: PaginationConfig,
    val cursorCodec: SortCursorCodec
) : PageRequestNormalizer {

    override fun normalize(request: RawPageRequest): PageRequest {
        val pageSize = parsePageSize(request.pageSize)
        val sorts = parseSorts(request.sorts)
        val cursor = parseCursor(request.cursor)

        val deDuplicatedSorts = applyDuplicateSortPolicy(sorts)
        val normalizedSorts = normalizeSorts(deDuplicatedSorts)
        val removedSorts = deDuplicatedSorts - normalizedSorts.toSet()
        val addedSorts = normalizedSorts - deDuplicatedSorts.toSet()

        val sortsWithCursorValues =
            if (cursor != null) mergeSortsWithCursor(normalizedSorts, cursor) else normalizedSorts

        return PageRequest(
            pageSize = pageSize,
            normalizedSorts = sortsWithCursorValues,
            removedSorts = removedSorts,
            addedSorts = addedSorts
        )
    }

    private fun parsePageSize(raw: String?): Int {
        val pageSize = when {
            raw == null -> config.defaultPageSize ?: 0
            else -> raw.toIntOrNull() ?: throw InvalidPageSizeException("pageSize must be a valid integer, got: '$raw'")
        }

        if (pageSize < 0) throw InvalidPageSizeException("pageSize must be >= 0, got: $pageSize")

        return pageSize.coerceAtMost(config.maxPageSize)
    }

    private fun parseCursor(raw: String?): SortCursor? {
        val token = raw?.takeIf { it.isNotBlank() } ?: return null
        return cursorCodec.decode(token) ?: throw InvalidCursorException("Cursor is invalid or malformed")
    }

    private fun parseSorts(rawSorts: List<String>): List<SortSpec> = rawSorts.mapNotNull { raw ->
        val parts = raw.split(",").map { it.trim() }.filter { it.isNotBlank() }
        if (parts.isEmpty()) return@mapNotNull null

        val field = parts[0]
        val direction = parts.getOrNull(1)
            ?.lowercase()
            ?.toSortDirection()
            ?: config.defaultSortDirection

        SortSpec(field = field, direction = direction)
    }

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

    private fun normalizeSorts(sorts: List<SortSpec>): List<SortSpec> {
        val tieBreaker = SortSpec(
            field = config.defaultTieBreakerField,
            direction = config.defaultSortDirection
        )

        if (sorts.isEmpty()) return listOf(tieBreaker)

        // If the tie-breaker is already present, truncate at its first occurrence (must be last).
        val firstTieBreakerIndex = sorts.indexOfFirst { it.field == config.defaultTieBreakerField }
        if (firstTieBreakerIndex >= 0) return sorts.take(firstTieBreakerIndex + 1)

        return sorts + tieBreaker
    }

    private fun mergeSortsWithCursor(sorts: List<SortSpec>, cursor: SortCursor): List<SortSpec> =
        sorts.map { sortSpec ->
            val anchor = cursor.anchors.firstOrNull { it.field == sortSpec.field && it.direction == sortSpec.direction }
                ?: throw InvalidCursorException(
                    "Cursor does not match requested sort (missing anchor for '${sortSpec.field},${sortSpec.direction.value}')"
                )

            sortSpec.copy(pivotValue = anchor.value)
        }
}