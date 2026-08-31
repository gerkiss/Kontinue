package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.less

/**
 * Compares a nullable column's null flag against the pivot row's, which is what places the null
 * rows on the right side of the non-null ones. Its [after] is always a real comparison, so a
 * nullable column always contributes a surviving disjunct.
 */
internal data class NullComponent(
    val spec: NullFlagSpec
) : ExposedComponent {

    override fun eq(): Op<Boolean> = spec.expression eq spec.pivotExpression

    override fun after(): Op<Boolean> = when (spec.direction) {
        SortDirection.ASC -> spec.expression.greater(spec.pivotExpression)
        SortDirection.DESC -> spec.expression.less(spec.pivotExpression)
    }
}
