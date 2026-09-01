package io.github.gerkiss.kontinue.core

public interface SortCursorBuilder {
    public fun build(
        config: PaginationConfig,
        plan: BoundSortPlan,
        referenceResolver: SortFieldReferenceResolver
    ): SortCursor
}

public object DefaultSortCursorBuilder : SortCursorBuilder {

    /**
     * An anchor is emitted for every sort of the plan, not only the bound ones, because the cursor
     * has to describe the ordering the client asked for. A sort that did not bind carries a null
     * value: there is no field to read it from, and nothing orders by it either.
     *
     * The cursor is stamped with [PaginationConfig.cursorVersion], which is what the request side
     * checks a returning token against.
     */
    override fun build(
        config: PaginationConfig,
        plan: BoundSortPlan,
        referenceResolver: SortFieldReferenceResolver
    ): SortCursor {
        val boundByField = plan.fields.associateBy { it.sort.field }

        val anchors = plan.normalizedSorts.map { sort ->
            val value = boundByField[sort.field]?.field?.resolveReference(referenceResolver)
            SortCursorAnchor(
                field = sort.field,
                direction = sort.direction,
                value = value
            )
        }

        return SortCursor(version = config.cursorVersion, anchors = anchors)
    }
}
