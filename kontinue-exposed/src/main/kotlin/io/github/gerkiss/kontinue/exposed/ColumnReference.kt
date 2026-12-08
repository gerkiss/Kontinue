package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldReference
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.EntityIDColumnType
import org.jetbrains.exposed.v1.core.dao.id.EntityID

/**
 * A [SortFieldReference] backed by an Exposed column.
 *
 * The column is held as nullable whatever it is declared as, so one type serves both, and an id
 * column is unwrapped to the column it wraps, so the field reads and compares the plain value.
 *
 * @param isNullable Whether the column can hold null in the rows being paged: its declared
 * nullability, unless [asNullable] marks it as nullable regardless
 */
@ConsistentCopyVisibility
internal data class ColumnReference<T : Comparable<T>> private constructor(
    val column: Column<T?>,
    override val isNullable: Boolean = column.columnType.nullable
) : SortFieldReference<T> {

    /** Returns this reference as nullable, for rows that can hold null in the column whatever its type declares. */
    fun asNullable(): ColumnReference<T> = copy(isNullable = true)

    companion object {

        @JvmName("fromNonNullableColumn")
        @Suppress("UNCHECKED_CAST")
        fun <T : Comparable<T>> from(
            column: Column<T>
        ): ColumnReference<T> = ColumnReference(column as Column<T?>)

        @JvmName("fromNullableColumn")
        fun <T : Comparable<T>> from(
            column: Column<T?>
        ): ColumnReference<T> = ColumnReference(column)

        @JvmName("fromEntityIdColumn")
        @Suppress("UNCHECKED_CAST")
        fun <T : Comparable<T>> from(
            column: Column<EntityID<T>>
        ): ColumnReference<T> {
            val entityIdColumn = column.unwrapEntityId()
            return ColumnReference(entityIdColumn as Column<T?>)
        }
    }
}

/** Returns this reference as the Exposed column behind it. Every reference this module builds is one. */
@Suppress("UNCHECKED_CAST")
internal fun <T : Comparable<T>> SortFieldReference<T>.exposedColumnReference(): ColumnReference<T> {
    val reference = this as? ColumnReference<T>
        ?: throw IllegalArgumentException(
            "Sort field reference of type '${this::class.simpleName ?: this::class.java.name}' is " +
                "not backed by an Exposed column. Declare sort fields through the Exposed registry builder."
        )

    return reference
}

/** Returns the column an `EntityID` column wraps, which holds the plain id value. */
@Suppress("UNCHECKED_CAST")
internal fun <T : Comparable<T>> Column<EntityID<T>>.unwrapEntityId(): Column<T> =
    (columnType as EntityIDColumnType<*>).idColumn as Column<T>

/** The Exposed column behind this field. */
internal val <T : Comparable<T>> SortField<T>.column: Column<T?>
    get() = reference.exposedColumnReference().column

/**
 * The column's name in the same "table.column" form the library uses to identify sort fields.
 * For an aliased column the table part is the alias, which is what tells the two sides of a
 * self-join apart.
 */
internal val Column<*>.qualifiedName: String get() = "${table.tableName}.$name"
