package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.lessEq

/** Compares a sort field's column against the pivot row's value for it. */
internal data class ValueComponent<T : Comparable<T>>(
    val field: BoundSortField<T>
) : ExposedComponent {

    private val reference get() = field.field.reference.exposedColumnReference()

    override fun eq(): Op<Boolean> =
        if (field.pivotValue == null) reference.column.isNull()
        else reference.column eq field.pivotValue

    /** Nothing is strictly after a null pivot, so this column contributes no term of its own. */
    override fun after(): Op<Boolean>? {
        val value = field.pivotValue ?: return null
        return when (field.sort.direction) {
            SortDirection.ASC -> reference.column.greater(value)
            SortDirection.DESC -> reference.column.less(value)
        }
    }

    /**
     * Returns the plain comparison every row at or after the pivot satisfies on this column alone, or
     * null for a null pivot, where there is none. A database can start an index range scan from it.
     */
    fun atOrAfter(): Op<Boolean>? {
        val value = field.pivotValue ?: return null
        return when (field.sort.direction) {
            SortDirection.ASC -> reference.column.greaterEq(value)
            SortDirection.DESC -> reference.column.lessEq(value)
        }
    }
}
