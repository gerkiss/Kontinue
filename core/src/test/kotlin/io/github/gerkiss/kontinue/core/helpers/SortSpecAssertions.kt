package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

internal fun assertSort(expected: SortSpec, actual: SortSpec?) {
    assertNotNull(actual, "Expected sort '${expected.field}' to be present, but it was not found")
    assertEquals(expected.field, actual.field, "Sort '${expected.field}' field mismatch")
    assertEquals(expected.direction, actual.direction, "Sort '${expected.field}' direction mismatch")
    assertEquals(expected.pivotValue, actual.pivotValue, "Sort '${expected.field}' pivotValue mismatch")
}

internal fun List<SortSpec>.assertHasSorts(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, firstOrNull { s -> s.field == it.field }) }

internal fun List<SortSpec>.assertHasExactlySorts(vararg sorts: SortSpec, label: String = "sort") {
    assertSortCount(sorts.size, label)
    assertHasSorts(*sorts)
}

internal fun List<SortSpec>.assertSortAt(index: Int, sort: SortSpec) {
    val entry = getOrNull(index)
    assertNotNull(entry, "Expected sort at index $index, but list has only $size element(s)")
    assertSort(sort, entry)
}

internal fun List<SortSpec>.assertSortCount(count: Int, label: String = "sort") =
    assertEquals(count, size, "Expected $count $label(s), got $size")
