package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region fields

fun assertBoundSortField(expected: BoundSortField<*>, actual: BoundSortField<*>?) {
    assertNotNull(actual, "Expected a bound field for '${expected.sort.field}', but it was not found")
    assertSort(expected.sort, actual.sort)
    assertSortField(expected.field, actual.field)
}

fun BoundSortPlan.assertHasOnlyBoundInOrder(vararg entries: Pair<SortSpec, SortField<*>>) {
    assertBoundCount(entries.size)
    entries.forEachIndexed { index, (sort, field) -> assertBoundAt(index, sort, field) }
}

fun List<BoundSortField<*>>.assertHasOnlyBoundInOrder(vararg expected: BoundSortField<*>) {
    assertEquals(expected.size, size, "Expected ${expected.size} bound field(s), got $size")
    expected.forEachIndexed { index, field -> assertBoundSortField(field, getOrNull(index)) }
}

fun BoundSortPlan.assertBoundAt(index: Int, sort: SortSpec, field: SortField<*>) {
    val entry = fields.getOrNull(index)
    assertNotNull(entry, "Expected a bound field at index $index, but the plan holds only ${fields.size}")
    assertBoundSortField(BoundSortField(sort = sort, field = field), entry)
}

fun BoundSortPlan.assertBoundCount(count: Int) =
    assertEquals(count, fields.size, "Expected $count bound field(s), got ${fields.size}")

// endregion
