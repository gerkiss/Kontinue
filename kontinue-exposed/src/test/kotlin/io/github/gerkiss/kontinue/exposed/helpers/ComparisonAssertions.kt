package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.exposed.RowValue
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ComparisonOp
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.QueryParameter
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Asserts that [actual] is a [T] comparing [column] with [pivot]. It reads the comparison's own
 * parts instead of rendering it, so it needs no database context.
 */
internal inline fun <reified T : ComparisonOp> assertComparison(column: Column<*>, pivot: Any?, actual: Op<Boolean>) {
    val comparison = assertIs<T>(actual, "Comparison operator mismatch")
    val compared = assertIs<QueryParameter<*>>(comparison.expr2, "Expected the pivot as a query parameter").value

    assertEquals(column, comparison.expr1, "Compared column mismatch")
    assertEquals(pivot, compared, "Compared pivot mismatch")
}

/**
 * Asserts that [actual] is a [T] comparing the row value of [columns] with the row value of
 * [pivots], read from its parts like [assertComparison].
 */
internal inline fun <reified T : ComparisonOp> assertRowComparison(
    columns: List<Column<*>>,
    pivots: List<Any?>,
    actual: Op<Boolean>
) {
    val comparison = assertIs<T>(actual, "Comparison operator mismatch")
    val compared = assertIs<RowValue>(comparison.expr1, "Expected the columns as a row value").expressions
    val values = assertIs<RowValue>(comparison.expr2, "Expected the pivots as a row value").expressions
        .map { assertIs<QueryParameter<*>>(it, "Expected each pivot as a query parameter").value }

    assertEquals(columns, compared, "Compared columns mismatch")
    assertEquals(pivots, values, "Compared pivots mismatch")
}
