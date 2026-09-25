package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldReference
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.EntityIDColumnType
import org.jetbrains.exposed.v1.core.dao.id.EntityID

@ConsistentCopyVisibility
internal data class ColumnReference<T : Comparable<T>> private constructor(
    val column: Column<T?>
) : SortFieldReference<T> {

    override val isNullable: Boolean
        get() = column.columnType.nullable

    companion object {

        @JvmName("fromNonNullableColumn")
        @Suppress("UNCHECKED_CAST")
        fun <T : Comparable<T>> from(
            column: Column<T>
        ): ColumnReference<T> {
            return ColumnReference(column as Column<T?>)
        }

        @JvmName("fromNullableColumn")
        fun <T : Comparable<T>> from(
            column: Column<T?>
        ): ColumnReference<T> {
            return ColumnReference(column)
        }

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

@Suppress("UNCHECKED_CAST")
internal fun <T : Comparable<T>> SortFieldReference<T>.exposedColumnReference(): ColumnReference<T> {
    val reference = this as? ColumnReference<T>
        ?: throw IllegalArgumentException(
            "Sort field reference of type '${this::class.simpleName ?: this::class.java.name}' is " +
                "not backed by an Exposed column. Declare sort fields through the Exposed registry builder."
        )

    return reference
}

@Suppress("UNCHECKED_CAST")
internal fun <T : Comparable<T>> Column<EntityID<T>>.unwrapEntityId(): Column<T> =
    (columnType as EntityIDColumnType<*>).idColumn as Column<T>