package io.github.gerkiss.kontinue.core

/**
 * The final sort order for one query, after the tie-breaker has been applied and the cursor
 * has been bound to it.
 *
 * @param applied The sorts to order by, carrying pivot values when paging from a cursor
 * @param removed Client sorts dropped because they follow the tie-breaker and cannot
 * affect the order
 * @param added Tie-breaker fields appended because the client did not request them
 */
public data class SortPlan(
    val applied: List<SortSpec>,
    val removed: List<SortSpec>,
    val added: List<SortSpec>
)

/**
 * Turns the sorts a query is willing to serve into the order it will actually run under, and binds
 * the cursor to that order.
 *
 * By the time this runs the sorts have been screened, so every one of them names a field the query
 * knows. What is left to decide is the tie-breaker — which fields to append and which sorts they
 * make pointless — and whether the given cursor belongs to the order that comes out.
 */
public interface SortPlanBuilder {

    /**
     * Returns the order the query runs in, with the cursor bound to it.
     *
     * @param config Supplies the direction for a tie-breaker field declared without one when no sort
     * precedes it
     * @param tieBreaker What makes a row of this query unique, in the order it is applied
     * @param sorts The client's sorts, already screened and qualified
     * @param cursor The cursor to bind to the resulting order, or null for a first page
     * @throws InvalidCursorException if [cursor] does not match the resulting order
     */
    public fun build(
        config: PaginationConfig,
        tieBreaker: List<TieBreakerField>,
        sorts: List<SortSpec>,
        cursor: SortCursor?
    ): SortPlan
}

/**
 * Appends each tie-breaker field the client did not ask for, in tie-breaker order, then drops every
 * sort after the last tie-breaker field, since the order is unique by then. The dropped client sorts
 * become [SortPlan.removed] and the appended fields [SortPlan.added].
 *
 * An appended field takes its own direction where it declares one, and otherwise the direction of
 * the sort before it, so that a single index read forwards or backwards serves the whole order. With
 * no sort before it, it takes [PaginationConfig.defaultSortDirection].
 *
 * A cursor has to match the result anchor for anchor, field and direction alike and in the same
 * order, or it is rejected with an [InvalidCursorException]. When it matches, each sort takes its
 * anchor's value as its pivot.
 */
public object DefaultSortPlanBuilder : SortPlanBuilder {

    override fun build(
        config: PaginationConfig,
        tieBreaker: List<TieBreakerField>,
        sorts: List<SortSpec>,
        cursor: SortCursor?
    ): SortPlan {
        val planned = applyTieBreaker(config, tieBreaker, sorts)
        val applied = if (cursor == null) planned else bindCursor(planned, cursor)

        return SortPlan(
            applied = applied,
            removed = sorts.filter { sort -> applied.none { it.field == sort.field } },
            added = applied.filter { sort -> sorts.none { it.field == sort.field } }
        )
    }

    /**
     * Appends the tie-breaker fields the client did not ask for, then drops any sort that
     * follows the point where the order becomes unique.
     */
    private fun applyTieBreaker(
        config: PaginationConfig,
        tieBreaker: List<TieBreakerField>,
        sorts: List<SortSpec>
    ): List<SortSpec> {
        if (tieBreaker.isEmpty()) return sorts

        val applied = sorts.toMutableList()

        for (tieBreakerField in tieBreaker) {
            if (applied.none { it.field == tieBreakerField.name }) {
                val direction = tieBreakerField.direction
                    ?: applied.lastOrNull()?.direction
                    ?: config.defaultSortDirection

                applied += SortSpec(field = tieBreakerField.name, direction = direction)
            }
        }

        val lastTieBreakerIndex = tieBreaker.maxOf { tieBreakerField ->
            applied.indexOfFirst { it.field == tieBreakerField.name }
        }

        return applied.take(lastTieBreakerIndex + 1)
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
                    "but this request sorts by [${sorts.joinToString { "${it.field},${it.direction.value}" }}]."
            )
        }

        return sorts.zip(cursor.anchors) { sort, anchor -> sort.copy(pivotValue = anchor.value) }
    }
}
