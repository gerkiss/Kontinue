package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

fun assertSort(expected: SortSpec, actual: SortSpec?) {
    assertNotNull(actual, "Expected sort '${expected.field}' to be present, but it was not found")
    assertEquals(expected.field, actual.field, "Sort '${expected.field}' field mismatch")
    assertEquals(expected.direction, actual.direction, "Sort '${expected.field}' direction mismatch")
    assertEquals(expected.pivotValue, actual.pivotValue, "Sort '${expected.field}' pivotValue mismatch")
}

fun PageRequest.assertHasNormalized(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, normalizedSorts.firstOrNull { s -> s.field == it.field }) }

fun PageRequest.assertHasAdded(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, addedSorts.firstOrNull { s -> s.field == it.field }) }

fun PageRequest.assertHasRemoved(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, removedSorts.firstOrNull { s -> s.field == it.field }) }

fun PageRequest.assertHasExactlyNormalized(vararg sorts: SortSpec) {
    assertNormalizedCount(sorts.size)
    assertHasNormalized(*sorts)
}

fun PageRequest.assertHasExactlyAdded(vararg sorts: SortSpec) {
    assertAddedCount(sorts.size)
    assertHasAdded(*sorts)
}

fun PageRequest.assertHasExactlyRemoved(vararg sorts: SortSpec) {
    assertRemovedCount(sorts.size)
    assertHasRemoved(*sorts)
}

fun PageRequest.assertNormalizedAt(index: Int, sort: SortSpec) {
    val entry = normalizedSorts.getOrNull(index)
    assertNotNull(
        entry,
        "Expected normalized sort at index $index, but list has only ${normalizedSorts.size} element(s)"
    )
    assertSort(sort, entry)
}

fun PageRequest.assertNormalizedCount(count: Int) =
    assertEquals(count, normalizedSorts.size, "Expected $count normalized sort(s), got ${normalizedSorts.size}")

fun PageRequest.assertAddedCount(count: Int) =
    assertEquals(count, addedSorts.size, "Expected $count added sort(s), got ${addedSorts.size}")

fun PageRequest.assertRemovedCount(count: Int) =
    assertEquals(count, removedSorts.size, "Expected $count removed sort(s), got ${removedSorts.size}")

fun PageRequest.assertNormalizedIsEmpty() = assertNormalizedCount(0)

fun PageRequest.assertAddedIsEmpty() = assertAddedCount(0)

fun PageRequest.assertRemovedIsEmpty() = assertRemovedCount(0)