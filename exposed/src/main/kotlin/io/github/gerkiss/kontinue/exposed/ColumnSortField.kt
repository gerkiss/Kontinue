package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortField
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
public fun <T : Comparable<T>> sortField(
    column: Column<T>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, table, mapper)

@JvmName("sortFieldNullableColumn")
public fun <T : Comparable<T>> sortField(
    column: Column<T?>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, table, mapper)

@JvmName("sortFieldEntityIdColumn")
public fun <T : Comparable<T>> sortField(
    column: Column<EntityID<T>>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, table, mapper)