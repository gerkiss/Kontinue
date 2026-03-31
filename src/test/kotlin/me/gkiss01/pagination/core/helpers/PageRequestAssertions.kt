package me.gkiss01.pagination.core.helpers

import me.gkiss01.pagination.core.PageRequest
import me.gkiss01.pagination.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

private fun assertSort(expected: SortSpec, actual: SortSpec?) {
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
    assertNormalizedSortCount(sorts.size)
    assertHasNormalized(*sorts)
}

fun PageRequest.assertHasExactlyAdded(vararg sorts: SortSpec) {
    assertAddedSortCount(sorts.size)
    assertHasAdded(*sorts)
}

fun PageRequest.assertHasExactlyRemoved(vararg sorts: SortSpec) {
    assertRemovedSortCount(sorts.size)
    assertHasRemoved(*sorts)
}

fun PageRequest.assertNormalizedOrder(vararg fields: String) {
    val actualFields = normalizedSorts.map { it.field }
    var remaining = actualFields
    for (field in fields) {
        val idx = remaining.indexOf(field)
        assertTrue(idx >= 0, "Expected '$field' to follow previous sort in $actualFields")
        remaining = remaining.drop(idx + 1)
    }
}

fun PageRequest.assertNormalizedSortCount(count: Int) =
    assertEquals(count, normalizedSorts.size, "Expected $count normalized sort(s), got ${normalizedSorts.size}")

fun PageRequest.assertAddedSortCount(count: Int) =
    assertEquals(count, addedSorts.size, "Expected $count added sort(s), got ${addedSorts.size}")

fun PageRequest.assertRemovedSortCount(count: Int) =
    assertEquals(count, removedSorts.size, "Expected $count removed sort(s), got ${removedSorts.size}")

fun PageRequest.assertAddedIsEmpty() =
    assertTrue(addedSorts.isEmpty(), "Expected no added sorts, but found: $addedSorts")

fun PageRequest.assertRemovedIsEmpty() =
    assertTrue(removedSorts.isEmpty(), "Expected no removed sorts, but found: $removedSorts")
