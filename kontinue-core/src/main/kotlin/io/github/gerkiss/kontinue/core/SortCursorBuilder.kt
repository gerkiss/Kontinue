package io.github.gerkiss.kontinue.core

/**
 * Reads the row a page ended on into the cursor the next page continues from.
 *
 * @see SortCursorSerializer for the step that turns the result into the token a client receives
 */
public interface SortCursorBuilder {

    /**
     * Returns the cursor the next page continues from, read out of the last row of this page.
     *
     * @param config Supplies the version to stamp the cursor with
     * @param plan The ordering the page was fetched in
     * @param referenceResolver Represents the last row of the page
     */
    public fun build(
        config: PaginationConfig,
        plan: BoundSortPlan,
        referenceResolver: SortFieldReferenceResolver
    ): SortCursor
}

/**
 * One anchor per sort of the plan, in plan order: the sort's field and direction, and the value the
 * last row holds for it, encoded by the field. The cursor is stamped with
 * [PaginationConfig.cursorVersion], which is what the request side checks a returning token against.
 */
public object DefaultSortCursorBuilder : SortCursorBuilder {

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
