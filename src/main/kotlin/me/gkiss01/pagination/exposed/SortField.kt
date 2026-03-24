package me.gkiss01.pagination.exposed

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.EntityIDColumnType
import org.jetbrains.exposed.v1.core.dao.id.EntityID

data class SortField<T : Comparable<T>>(
    val name: String,
    val table: String,
    val column: Column<T?>,
    val mapper: ColumnValueMapper<T>
) {
    val qualifiedName: String
        get() = "$table.$name"
}

@Suppress("UNCHECKED_CAST")
fun <T : Comparable<T>> sortField(
    column: Column<T>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = buildSortField(
    name = name ?: column.name,
    table = table ?: column.table.tableName,
    column = column as Column<T?>,
    mapper = mapper
)

@JvmName("sortFieldNullable")
fun <T : Comparable<T>> sortField(
    column: Column<T?>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = buildSortField(
    name = name ?: column.name,
    table = table ?: column.table.tableName,
    column = column,
    mapper = mapper
)

@JvmName("sortFieldEntityId")
fun <T : Comparable<T>> sortField(
    column: Column<EntityID<T>>,
    name: String? = null,
    table: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> {
    val idColumn = column.unwrapEntityId()
    return buildSortField(
        name = name ?: idColumn.name,
        table = table ?: idColumn.table.tableName,
        column = idColumn,
        mapper = mapper
    )
}

private fun <T : Comparable<T>> buildSortField(
    name: String,
    table: String,
    column: Column<T?>,
    mapper: ColumnValueMapper<T>?
): SortField<T> = SortField(
    name = name,
    table = table,
    column = column,
    mapper = mapper ?: defaultColumnValueMapper()
)

@Suppress("UNCHECKED_CAST")
private fun <T : Comparable<T>> Column<EntityID<T>>.unwrapEntityId(): Column<T?> =
    (columnType as EntityIDColumnType<*>).idColumn as Column<T?>