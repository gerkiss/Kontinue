package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.NullSortOrder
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
 * The redundant bound Fast mode puts in front of the cursor's condition. Every row from the pivot
 * onwards satisfies it, so it selects nothing more, but a database can start an index range scan
 * from it, where the condition's `OR` chain alone is only a filter.
 *
 * It compares [fields] with the pivot row: `>=` for an ascending sort, `<=` for a descending one.
 * Where the database seeks on row values it compares them all as one, `(status, id) >= ('B', 600001)`,
 * and the scan starts at the cursor's own row. Elsewhere it compares the first field alone,
 * `status >= 'B'`, and the scan starts at the first row holding that value. Both come from Markus
 * Winand's [Use The Index, Luke](https://use-the-index-luke.com/sql/partial-results/fetch-next-page):
 * the first is a row value seek, the second is *indexing equivalent logic*.
 *
 * Only [over] builds one, and it chooses the fields.
 */
internal class FastBound private constructor(
    val fields: List<BoundSortField<*>>,
    private val direction: SortDirection
) : Op<Boolean>() {

    override fun toQueryBuilder(queryBuilder: QueryBuilder) {
        comparison(rowValues = currentDialect.seeksOnRowValues()).toQueryBuilder(queryBuilder)
    }

    /** Returns the comparison over every field when [rowValues] is true, and over the first field otherwise. */
    fun comparison(rowValues: Boolean): ComparisonOp {
        val compared = if (rowValues) fields else fields.take(1)
        val operands = compared.map { it.columnAndPivot() }

        val (left, right) = if (operands.size == 1) {
            operands.single()
        } else {
            RowValue(operands.map { it.first }) to RowValue(operands.map { it.second })
        }

        return when (direction) {
            SortDirection.ASC -> GreaterEqOp(left, right)
            SortDirection.DESC -> LessEqOp(left, right)
        }
    }

    companion object {

        /**
         * Returns the bound over the leading [fields] it can cover, or null when it cannot cover even
         * the first.
         *
         * It covers them while they share the first field's direction, and stops at a nullable field
         * unless the pivot row holds a value for it and [nullSortOrder] places its nulls first. With
         * the nulls last, the rows after the pivot include nulls, which no comparison admits; with a
         * null in the pivot row, there is no value to compare with.
         */
        fun over(fields: List<BoundSortField<*>>, nullSortOrder: NullSortOrder): FastBound? {
            val direction = fields.firstOrNull()?.sort?.direction ?: return null
            val covered = fields.takeWhile { it.sort.direction == direction && it.canBeBounded(nullSortOrder) }

            return if (covered.isEmpty()) null else FastBound(covered, direction)
        }

        private fun BoundSortField<*>.canBeBounded(nullSortOrder: NullSortOrder): Boolean =
            !field.reference.isNullable || (nullSortOrder == NullSortOrder.NULLS_FIRST && pivotValue != null)
    }
}

/** This field's column, and its pivot value as a parameter of the column's type. */
private fun <T : Comparable<T>> BoundSortField<T>.columnAndPivot(): Pair<Expression<*>, Expression<*>> {
    val column = field.reference.exposedColumnReference().column

    return column to QueryParameter(checkNotNull(pivotValue), column.columnType)
}
