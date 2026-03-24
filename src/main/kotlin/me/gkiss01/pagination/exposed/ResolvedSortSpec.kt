package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortSpec
import org.jetbrains.exposed.v1.core.Column

internal data class ResolvedSortSpec<T : Comparable<T>>(
    val sort: SortSpec,
    val column: Column<T?>,
    val mapper: ColumnValueMapper<T>
) {
    val field: String
        get() = sort.field

    val direction
        get() = sort.direction

    val isNullable: Boolean
        get() = column.columnType.nullable

    val pivotValue: T?
        get() = mapper.valueFromString(sort.pivotValue, column)
}