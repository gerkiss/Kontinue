package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.exposed.OrderByEntry
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region helpers

private fun assertOrderByEntry(expected: OrderByEntry, actual: OrderByEntry?) {
    assertNotNull(actual, "Expected an orderBy entry for ${expected.expression}, but it was not found")
    assertEquals(expected.expression, actual.expression, "OrderBy entry expression mismatch")
    assertEquals(expected.sortOrder, actual.sortOrder, "OrderBy entry for ${expected.expression} sort order mismatch")
}

// endregion

// region orderBy

internal fun List<OrderByEntry>.assertHasOrderBy(expected: OrderByEntry) =
    assertOrderByEntry(expected, firstOrNull { it.expression == expected.expression })

internal fun List<OrderByEntry>.assertHasExactlyOrderBy(vararg expected: OrderByEntry) {
    assertOrderByCount(expected.size)
    expected.forEach { assertHasOrderBy(it) }
}

internal fun List<OrderByEntry>.assertOrderByAt(index: Int, expression: Expression<*>, sortOrder: SortOrder) {
    val entry = getOrNull(index)
    assertNotNull(entry, "Expected an orderBy entry at index $index, but list has only $size element(s)")
    assertOrderByEntry(OrderByEntry(expression, sortOrder), entry)
}

internal fun List<OrderByEntry>.assertOrderByCount(count: Int) =
    assertEquals(count, size, "Expected $count orderBy entry(ies), got $size")

internal fun List<OrderByEntry>.assertOrderByIsEmpty() = assertOrderByCount(0)

// endregion
