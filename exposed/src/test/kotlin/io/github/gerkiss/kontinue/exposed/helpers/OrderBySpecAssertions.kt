package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.exposed.OrderBySpec
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region helpers

private fun assertOrderBy(expression: Expression<*>, sortOrder: SortOrder, actual: Pair<Expression<*>, SortOrder>?) {
    assertNotNull(actual, "Expected orderBy entry for expression $expression to be present, but it was not found")
    assertEquals(expression, actual.first, "OrderBy entry for expression $expression expression mismatch")
    assertEquals(sortOrder, actual.second, "OrderBy entry for expression $expression sort order mismatch")
}

// endregion

// region orderBy

internal fun OrderBySpec.assertHasOrderBy(expression: Expression<*>, sortOrder: SortOrder) =
    assertOrderBy(expression, sortOrder, orderBy.firstOrNull { it.first == expression })

internal fun OrderBySpec.assertHasExactlyOrderBy(vararg entries: Pair<Expression<*>, SortOrder>) {
    assertOrderByCount(entries.size)
    entries.forEach { (expr, order) -> assertHasOrderBy(expr, order) }
}

internal fun OrderBySpec.assertOrderByAt(index: Int, expression: Expression<*>, sortOrder: SortOrder) {
    val entry = orderBy.getOrNull(index)
    assertNotNull(entry, "Expected orderBy entry at index $index, but list has only ${orderBy.size} element(s)")
    assertOrderBy(expression, sortOrder, entry)
}

internal fun OrderBySpec.assertOrderByCount(count: Int) =
    assertEquals(count, orderBy.size, "Expected $count orderBy entry(ies), got ${orderBy.size}")

internal fun OrderBySpec.assertOrderByIsEmpty() = assertOrderByCount(0)

// endregion
