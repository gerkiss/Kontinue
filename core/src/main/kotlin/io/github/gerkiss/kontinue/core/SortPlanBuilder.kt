package io.github.gerkiss.kontinue.core

/**
 * The final sort order for one query, after the tie-breaker has been applied and the cursor
 * has been bound to it.
 *
 * @param normalizedSorts The sorts to order by, carrying pivot values when paging from a cursor
 * @param removedSorts Client sorts dropped because they follow the tie-breaker and cannot
 * affect the order
 * @param addedSorts Tie-breaker components appended because the client did not request them
 */
public data class SortPlan(
    val normalizedSorts: List<SortSpec>,
    val removedSorts: List<SortSpec>,
    val addedSorts: List<SortSpec>
)

public interface SortPlanBuilder {
    public fun build(
        config: PaginationConfig,
        tieBreaker: List<TieBreakerField>,
        requestedSorts: List<SortSpec>,
        cursor: SortCursor?
    ): SortPlan
}

public object DefaultSortPlanBuilder : SortPlanBuilder {

    override fun build(
        config: PaginationConfig,
        tieBreaker: List<TieBreakerField>,
        requestedSorts: List<SortSpec>,
        cursor: SortCursor?
    ): SortPlan {
        val normalizedSorts = applyTieBreaker(config, tieBreaker, requestedSorts)

        return SortPlan(
            normalizedSorts = if (cursor == null) normalizedSorts else bindCursor(normalizedSorts, cursor),
            removedSorts = requestedSorts - normalizedSorts.toSet(),
            addedSorts = normalizedSorts - requestedSorts.toSet()
        )
    }

    /**
     * Appends the tie-breaker components the client did not ask for, then drops any sort that
     * follows the point where the order becomes unique.
     */
    private fun applyTieBreaker(
        config: PaginationConfig,
        tieBreaker: List<TieBreakerField>,
        requestedSorts: List<SortSpec>
    ): List<SortSpec> {
        if (tieBreaker.isEmpty()) return requestedSorts

        val sorts = requestedSorts.toMutableList()

        for (component in tieBreaker) {
            if (sorts.none { it.field == component.name }) {
                sorts += SortSpec(
                    field = component.name,
                    direction = component.direction ?: config.defaultSortDirection
                )
            }
        }

        val lastTieBreakerIndex = tieBreaker.maxOf { component ->
            sorts.indexOfFirst { it.field == component.name }
        }

        return sorts.take(lastTieBreakerIndex + 1)
    }

    /**
     * A cursor points at one row within one specific ordering, so it is only meaningful for that
     * ordering. Anything else — a missing anchor, a leftover one, a different direction, or the
     * same fields in another order — would page from a boundary that does not belong to the
     * requested sort.
     */
    private fun bindCursor(sorts: List<SortSpec>, cursor: SortCursor): List<SortSpec> {
        val matches = cursor.anchors.size == sorts.size &&
            sorts.zip(cursor.anchors).all { (sort, anchor) ->
                sort.field == anchor.field && sort.direction == anchor.direction
            }

        if (!matches) {
            throw InvalidCursorException(
                "Cursor does not match the requested sort order. The cursor was created for " +
                    "[${cursor.anchors.joinToString { "${it.field},${it.direction.value}" }}] " +
                    "but this request sorts by [${sorts.joinToString { "${it.field},${it.direction.value}" }}]"
            )
        }

        return sorts.zip(cursor.anchors) { sort, anchor -> sort.copy(pivotValue = anchor.value) }
    }
}
