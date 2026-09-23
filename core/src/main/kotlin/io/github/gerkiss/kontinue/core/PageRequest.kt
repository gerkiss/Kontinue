package io.github.gerkiss.kontinue.core

/**
 * A parsed and validated page request, before any table is known.
 *
 * The sorts are exactly what the client asked for, after page-size and duplicate policies have
 * been applied. The tie-breaker is not part of them yet, and the cursor is decoded but not yet
 * bound to them, because both depend on the tables the query runs against.
 *
 * @param duplicateSorts What [PaginationConfig.duplicateSortPolicy] discarded to leave [sorts]
 * naming each field once, carried so that [PageMetadata] can report it back to the client
 * @param pageSize How many rows the page holds, or 0 for no limit. It stays below [Int.MAX_VALUE]
 * because one row beyond the page is fetched to detect whether a next page exists.
 */
public data class PageRequest(
    val pageSize: Int,
    val sorts: List<SortSpec>,
    val cursor: SortCursor?,
    val duplicateSorts: List<SortSpec> = emptyList()
) {
    init {
        require(pageSize >= 0) { "pageSize must be >= 0, got: $pageSize" }
        require(pageSize < Int.MAX_VALUE) {
            "pageSize must be < ${Int.MAX_VALUE}, because one row beyond the page is fetched to " +
                "detect a next page, and there is no room for it at that size."
        }
    }
}
