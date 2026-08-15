package io.github.gerkiss.kontinue.core

public interface SortCursorBuilder {
    public fun build(lookup: SortFieldLookup, referenceResolver: SortFieldReferenceResolver): SortCursor
}

public object DefaultSortCursorBuilder : SortCursorBuilder {

    override fun build(lookup: SortFieldLookup, referenceResolver: SortFieldReferenceResolver): SortCursor {
        val resolvedByField = lookup.resolvedFields.associateBy { it.sort.field }

        val anchors = lookup.normalizedSorts.map { sort ->
            val value = resolvedByField[sort.field]?.field?.resolveReference(referenceResolver)
            SortCursorAnchor(
                field = sort.field,
                direction = sort.direction,
                value = value
            )
        }

        return SortCursor(anchors = anchors)
    }
}