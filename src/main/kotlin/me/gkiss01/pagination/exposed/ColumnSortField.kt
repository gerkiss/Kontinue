package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortField
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID

private fun <T : Comparable<T>> ColumnReference<T>.toSortField(
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = SortField(
    reference = this,
    valueMapper = ColumnBoundValueMapper(
        column = column,
        mapper = mapper ?: DefaultColumnValueMapper()
    ),
    name = name ?: column.name,
    table = table ?: column.table.tableName
)

@JvmName("sortFieldNonNullableColumn")
fun <T : Comparable<T>> sortField(
    column: Column<T>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, table, mapper)

@JvmName("sortFieldNullableColumn")
fun <T : Comparable<T>> sortField(
    column: Column<T?>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, table, mapper)

@JvmName("sortFieldEntityIdColumn")
fun <T : Comparable<T>> sortField(
    column: Column<EntityID<T>>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, table, mapper)