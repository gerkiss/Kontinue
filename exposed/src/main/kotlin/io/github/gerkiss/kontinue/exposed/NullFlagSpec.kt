package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Expression

/**
 * The null flag of one nullable sort field: `CASE WHEN col IS NULL THEN 1 ELSE 0 END`.
 *
 * SQL leaves it to the dialect where null rows sort, so the library does not sort by the column
 * alone. It sorts by this flag first, which puts the two groups on a definite side of each other,
 * and only then by the value.
 *
 * @param expression The flag over the column: 0 for a row holding a value, 1 for a null one
 * @param direction What that ordering makes of it — ASC to end on the nulls, DESC to start on them
 * @param pivotExpression The same flag for the pivot row, as a literal, so the WHERE clause can
 * compare the two and tell which side of the null boundary a row falls on
 */
internal data class NullFlagSpec(
    val expression: Expression<Int>,
    val direction: SortDirection,
    val pivotExpression: Expression<Int>
)
