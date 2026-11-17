package io.github.gerkiss.kontinue.exposed.helpers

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
