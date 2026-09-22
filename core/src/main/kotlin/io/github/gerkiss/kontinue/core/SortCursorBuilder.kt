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
     * The cursor is stamped with [PaginationConfig.cursorVersion], which is what the request side
     * checks a returning token against.
     */
    override fun build(
        config: PaginationConfig,
        plan: BoundSortPlan,
        referenceResolver: SortFieldReferenceResolver
    ): SortCursor {
        val anchors = plan.fields.map { bound ->
            SortCursorAnchor(
                field = bound.sort.field,
                direction = bound.sort.direction,
                value = bound.field.resolveReference(referenceResolver)
            )
        }

        return SortCursor(version = config.cursorVersion, anchors = anchors)
    }
}
