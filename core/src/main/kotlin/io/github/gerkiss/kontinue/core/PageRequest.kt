package io.github.gerkiss.kontinue.core

/**
 * A parsed and validated page request, before any table is known.
 *
 * The sorts are exactly what the client asked for, after page-size and duplicate policies have
 * been applied. The tie-breaker is not part of them yet, and the cursor is decoded but not yet
 * bound to them, because both depend on the tables the query runs against.
 *
 * @param pageSize How many rows the page holds, or 0 for no limit. It stays below [Int.MAX_VALUE]
 * because one row beyond the page is fetched to detect whether a next page exists.
 */
public data class PageRequest(
    val pageSize: Int,
    val sorts: List<SortSpec>,
    val cursor: SortCursor?
) {
    init {
        require(pageSize >= 0) { "pageSize must be >= 0, got: $pageSize" }
        require(pageSize < Int.MAX_VALUE) {
            "pageSize must be < ${Int.MAX_VALUE}, because one row beyond the page is fetched to " +
                "detect a next page, and there is no room for it at that size."
        }
    }
}
