package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

fun assertSort(expected: SortSpec, actual: SortSpec?) {
    assertNotNull(actual, "Expected sort '${expected.field}' to be present, but it was not found")
    assertEquals(expected.field, actual.field, "Sort '${expected.field}' field mismatch")
    assertEquals(expected.direction, actual.direction, "Sort '${expected.field}' direction mismatch")
    assertEquals(expected.pivotValue, actual.pivotValue, "Sort '${expected.field}' pivotValue mismatch")
}

fun List<SortSpec>.assertHasSorts(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, firstOrNull { s -> s.field == it.field }) }

fun List<SortSpec>.assertHasOnlySorts(vararg sorts: SortSpec, label: String = "sort") {
    assertSortCount(sorts.size, label)
    assertHasSorts(*sorts)
}

fun List<SortSpec>.assertHasOnlySortsInOrder(vararg sorts: SortSpec, label: String = "sort") {
    assertSortCount(sorts.size, label)
    sorts.forEachIndexed { index, sort -> assertSortAt(index, sort) }
}

fun List<SortSpec>.assertSortAt(index: Int, sort: SortSpec) {
    val actual = getOrNull(index)
    assertNotNull(actual, "Expected sort at index $index, but list has only $size element(s)")
    assertSort(sort, actual)
}

fun List<SortSpec>.assertSortCount(count: Int, label: String = "sort") =
    assertEquals(count, size, "Expected $count $label(s), got $size")
