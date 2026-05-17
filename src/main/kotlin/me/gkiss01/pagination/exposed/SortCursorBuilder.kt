package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortCursor
import me.gkiss01.pagination.core.SortCursorAnchor
import org.jetbrains.exposed.v1.core.ResultRow

internal interface SortCursorBuilder {
    fun build(orderBy: OrderBySpec, lastRow: ResultRow): SortCursor
}

internal class DefaultSortCursorBuilder : SortCursorBuilder {

    override fun build(orderBy: OrderBySpec, lastRow: ResultRow): SortCursor {
        val resolvedByField = orderBy.fieldResolution.resolvedSorts.associateBy { it.field }

        val anchors = orderBy.fieldResolution.normalizedSorts.map { sort ->
            val value = resolvedByField[sort.field]?.encodeFrom(lastRow)
            SortCursorAnchor(
                field = sort.field,
                direction = sort.direction,
                value = value
            )
        }

        return SortCursor(anchors = anchors)
    }

    private fun <T : Comparable<T>> ResolvedSortSpec<T>.encodeFrom(row: ResultRow): String? {
        val value = row.getOrNull(column)
        return mapper.valueToString(value, column)
    }
}