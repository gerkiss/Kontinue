package io.github.gerkiss.kontinue.core

/**
 * A parsed and validated page request, before any table is known.
 *
 * The sorts are exactly what the client asked for, after page-size and duplicate policies have
 * been applied. The tie-breaker is not part of them yet, and the cursor is decoded but not yet
 * bound to them, because both depend on the tables the query runs against.
 */
public data class PageRequest(
    val pageSize: Int,
    val sorts: List<SortSpec>,
    val cursor: SortCursor?
)
