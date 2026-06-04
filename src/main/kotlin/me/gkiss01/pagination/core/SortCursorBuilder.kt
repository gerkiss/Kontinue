package me.gkiss01.pagination.core

internal interface SortCursorBuilder {
    fun build(lookup: SortFieldLookup, referenceResolver: SortFieldReferenceResolver): SortCursor
}

internal class DefaultSortCursorBuilder : SortCursorBuilder {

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