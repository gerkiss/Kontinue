package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortField
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.EntityIDColumnType
import org.jetbrains.exposed.v1.core.dao.id.EntityID

/**
 * The table part of the name comes from the column's own table, which for an aliased column is the
 * alias. That is what keeps the two sides of a self-join apart.
 */
private fun <T : Comparable<T>> ColumnReference<T>.toSortField(
    name: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = SortField(
    reference = this,
    valueMapper = ColumnBoundValueMapper(
        column = column,
        mapper = mapper ?: DefaultColumnValueMapper()
    ),
    name = name ?: column.name,
    table = column.table.tableName
)

@JvmName("sortFieldNonNullableColumn")
internal fun <T : Comparable<T>> sortField(
    column: Column<T>,
    name: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, mapper)

@JvmName("sortFieldNullableColumn")
internal fun <T : Comparable<T>> sortField(
    column: Column<T?>,
    name: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, mapper)

@JvmName("sortFieldEntityIdColumn")
internal fun <T : Comparable<T>> sortField(
    column: Column<EntityID<T>>,
    name: String? = null,
    mapper: ColumnValueMapper<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, mapper)

/**
 * Builds a sort field for a column whose value type is not known statically, as is the case for
 * the columns behind [org.jetbrains.exposed.v1.core.Table.primaryKey].
 *
 * The type argument is a placeholder. Both the reference and the default value mapper delegate
 * every conversion to the column's own [org.jetbrains.exposed.v1.core.ColumnType], so nothing
 * downstream depends on it surviving erasure.
 */
@Suppress("UNCHECKED_CAST")
internal fun sortFieldForErasedColumn(column: Column<*>): SortField<*> {
    val reference = if (column.columnType is EntityIDColumnType<*>) {
        ColumnReference.from(column as Column<EntityID<Int>>)
    } else {
        ColumnReference.from(column as Column<Int?>)
    }

    return reference.toSortField()
}