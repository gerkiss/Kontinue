package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.exposed.OrderByEntry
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

internal fun List<OrderByEntry>.assertHasOrderBy(vararg entries: OrderByEntry) =
    entries.forEach { assertOrderByEntry(it, firstOrNull { e -> e.expression == it.expression }) }

internal fun List<OrderByEntry>.assertHasOnlyOrderBy(vararg entries: OrderByEntry) {
    assertOrderByCount(entries.size)
    assertHasOrderBy(*entries)
}

internal fun List<OrderByEntry>.assertHasOnlyOrderByInOrder(vararg entries: OrderByEntry) {
    assertOrderByCount(entries.size)
    entries.forEachIndexed { index, entry -> assertOrderByAt(index, entry) }
}

internal fun List<OrderByEntry>.assertOrderByAt(index: Int, entry: OrderByEntry) {
    val actual = getOrNull(index)
    assertNotNull(actual, "Expected an orderBy entry at index $index, but list has only $size element(s)")
    assertOrderByEntry(entry, actual)
}

internal fun List<OrderByEntry>.assertOrderByCount(count: Int) =
    assertEquals(count, size, "Expected $count orderBy entry(ies), got $size")

// endregion
