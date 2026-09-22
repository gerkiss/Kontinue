package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region fields

internal fun BoundSortPlan.assertBoundAt(index: Int, sort: SortSpec, field: SortField<*>) {
    val entry = fields.getOrNull(index)
    assertNotNull(entry, "Expected a bound field at index $index, but the plan holds only ${fields.size}")
    assertSort(sort, entry.sort)
    assertSortField(field, entry.field)
}

internal fun BoundSortPlan.assertHasExactlyBound(vararg entries: Pair<SortSpec, SortField<*>>) {
    assertBoundCount(entries.size)
    entries.forEachIndexed { index, (sort, field) -> assertBoundAt(index, sort, field) }
}

internal fun BoundSortPlan.assertBoundCount(count: Int) =
    assertEquals(count, fields.size, "Expected $count bound field(s), got ${fields.size}")

internal fun BoundSortPlan.assertBoundIsEmpty() = assertBoundCount(0)

// endregion
