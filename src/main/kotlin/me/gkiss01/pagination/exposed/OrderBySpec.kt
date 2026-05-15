package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortSpec
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder

internal data class OrderBySpec(
    val normalizedSorts: List<SortSpec>,
    val appliedSorts: List<SortSpec>,
    val ignoredSorts: List<SortSpec>,
    val orderBy: List<Pair<Expression<*>, SortOrder>>,
    val resolvedSorts: List<ResolvedSortSpec<*>>,
    val nullFlagSpecBuilder: NullFlagSpecBuilder
)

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

internal fun <T : Comparable<T>> ResolvedSortSpec<T>.toValueComponent(): ValueComponent<T> =
    ValueComponent(column, direction, pivotValue)