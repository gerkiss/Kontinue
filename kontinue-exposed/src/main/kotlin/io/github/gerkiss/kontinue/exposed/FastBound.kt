package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.FastBoundPlan
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.exposed.utils.seeksOnRowValues
import org.jetbrains.exposed.v1.core.ComparisonOp
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.GreaterEqOp
import org.jetbrains.exposed.v1.core.LessEqOp
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.QueryBuilder
import org.jetbrains.exposed.v1.core.QueryParameter
import org.jetbrains.exposed.v1.core.vendors.currentDialect

/**
 * Renders a [FastBoundPlan] in front of the cursor's condition.
 *
 * Where the database seeks on row values it compares all the plan's fields as one,
 * `(status, id) >= ('B', 600001)`, and the scan starts at the cursor's own row. Elsewhere it compares
 * the first field alone, `status >= 'B'`, and the scan starts at the first row holding that value.
 * Both come from Markus Winand's
 * [Use The Index, Luke](https://use-the-index-luke.com/sql/partial-results/fetch-next-page): the first
 * is a row value seek, the second is *indexing equivalent logic*.
 */
internal class FastBound(val plan: FastBoundPlan) : Op<Boolean>() {

    override fun toQueryBuilder(queryBuilder: QueryBuilder) {
        comparison(rowValues = currentDialect.seeksOnRowValues()).toQueryBuilder(queryBuilder)
    }

    /** Returns the comparison over every field when [rowValues] is true, and over the first field otherwise. */
    fun comparison(rowValues: Boolean): ComparisonOp {
        val compared = if (rowValues) plan.fields else plan.fields.take(1)
        val operands = compared.map { it.columnAndPivot() }

        val (left, right) = if (operands.size == 1) {
            operands.single()
        } else {
            RowValue(operands.map { it.first }) to RowValue(operands.map { it.second })
        }

        return when (plan.direction) {
            SortDirection.ASC -> GreaterEqOp(left, right)
            SortDirection.DESC -> LessEqOp(left, right)
        }
    }

    private fun <T : Comparable<T>> BoundSortField<T>.columnAndPivot(): Pair<Expression<*>, Expression<*>> {
        val column = field.column

        return column to QueryParameter(checkNotNull(pivotValue), column.columnType)
    }
}
