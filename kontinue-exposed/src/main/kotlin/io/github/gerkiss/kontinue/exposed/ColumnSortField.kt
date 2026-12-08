package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.exposed.codec.requireSortCursorValueCodec
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.EntityIDColumnType
import org.jetbrains.exposed.v1.core.dao.id.EntityID

/**
 * The table part of the name comes from the column's own table, which for an aliased column is the
 * alias. That is what keeps the two sides of a self-join apart.
 *
 * The codec is resolved here rather than the first time a value is encoded, which makes an
 * unsupported column type a startup failure rather than one when a client asks for the second page.
 */
private fun <T : Comparable<T>> ColumnReference<T>.toSortField(
    name: String? = null,
    valueCodec: SortCursorValueCodec<T>? = null
): SortField<T> = SortField(
    reference = this,
    valueCodec = valueCodec ?: column.requireSortCursorValueCodec(),
    name = name ?: column.name,
    table = column.table.tableName
)

/**
 * Returns a sort field for [column], named [name] or after the column, whose values travel through
 * [valueCodec] or the built-in codec for the column's type.
 */
@JvmName("sortFieldNonNullableColumn")
internal fun <T : Comparable<T>> sortField(
    column: Column<T>,
    name: String? = null,
    valueCodec: SortCursorValueCodec<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, valueCodec)

/**
 * Returns a sort field for the nullable [column], named [name] or after the column, whose values travel
 * through [valueCodec] or the built-in codec for the column's type.
 */
@JvmName("sortFieldNullableColumn")
internal fun <T : Comparable<T>> sortField(
    column: Column<T?>,
    name: String? = null,
    valueCodec: SortCursorValueCodec<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, valueCodec)

/**
 * Returns a sort field for the id [column], named [name] or after the column. It reads, compares and
 * carries the value the `EntityID` wraps, through [valueCodec] or the built-in codec for that
 * value's type.
 */
@JvmName("sortFieldEntityIdColumn")
internal fun <T : Comparable<T>> sortField(
    column: Column<EntityID<T>>,
    name: String? = null,
    valueCodec: SortCursorValueCodec<T>? = null
): SortField<T> = ColumnReference.from(column).toSortField(name, valueCodec)

/**
 * Builds a sort field for a column whose value type is not known statically, as is the case for
 * the columns behind [org.jetbrains.exposed.v1.core.Table.primaryKey], which are `Column<*>`.
 *
 * `Int` is a placeholder, not a claim about the key: a text, UUID or mixed composite key works the
 * same. The value is never cast to it, because every step that touches a value is generic and ends
 * up in the column's own [org.jetbrains.exposed.v1.core.ColumnType] — reading the row, encoding
 * into the cursor, and decoding back into the WHERE clause alike. Only the compiler ever sees the
 * placeholder.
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
