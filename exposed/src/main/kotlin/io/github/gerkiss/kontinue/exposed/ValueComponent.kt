package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.or

/**
 * Compares a sort field's column against the pivot row's value for it.
 *
 * The rows after the pivot depend on whether the pivot is a value or null, and on where the null rows
 * are placed. For `score ASC` they are:
 *
 * - on the value 3.14, nulls first: `score > 3.14`
 * - on the value 3.14, nulls last: `score > 3.14 OR score IS NULL`
 * - on null, nulls first: `score IS NOT NULL`
 * - on null, nulls last: none, so [after] returns null
 *
 * A field that is not nullable has only the first case.
 *
 * @param nullSortOrder Where the null rows of a nullable field are placed. Ignored for a field that
 * is not nullable.
 */
internal data class ValueComponent<T : Comparable<T>>(
    val field: BoundSortField<T>,
    val nullSortOrder: NullSortOrder
) : ExposedComponent {

    private val column: Column<T?> = field.field.reference.exposedColumnReference().column

    private val nullsLast: Boolean = field.field.reference.isNullable && nullSortOrder == NullSortOrder.NULLS_LAST

    override fun eq(): Op<Boolean> {
        val pivot = field.pivotValue

        return if (pivot == null) column.isNull() else column eq pivot
    }

    override fun after(): Op<Boolean>? {
        val pivot = field.pivotValue

        return when {
            pivot == null && nullsLast -> null
            pivot == null -> column.isNotNull()
            nullsLast -> beyond(pivot) or column.isNull()
            else -> beyond(pivot)
        }
    }

    private fun beyond(pivot: T): Op<Boolean> = when (field.sort.direction) {
        SortDirection.ASC -> column.greater(pivot)
        SortDirection.DESC -> column.less(pivot)
    }
}
