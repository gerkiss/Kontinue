package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region helpers

private fun assertBoundField(sort: SortSpec, field: SortField<*>, actual: BoundSortField<*>?) {
    assertNotNull(actual, "Expected bound field '${sort.field}' to be present, but it was not found")
    assertEquals(sort, actual.sort, "Bound field '${sort.field}' sort mismatch")
    assertEquals(field, actual.field, "Bound field '${sort.field}' field mismatch")
}

// endregion

// region normalizedSorts

internal fun BoundSortPlan.assertHasNormalized(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, normalizedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun BoundSortPlan.assertHasExactlyNormalized(vararg sorts: SortSpec) {
    assertNormalizedCount(sorts.size)
    assertHasNormalized(*sorts)
}

internal fun BoundSortPlan.assertNormalizedCount(count: Int) =
    assertEquals(count, normalizedSorts.size, "Expected $count normalized sort(s), got ${normalizedSorts.size}")

internal fun BoundSortPlan.assertNormalizedIsEmpty() = assertNormalizedCount(0)

// endregion

// region appliedSorts

internal fun BoundSortPlan.assertHasApplied(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, appliedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun BoundSortPlan.assertHasExactlyApplied(vararg sorts: SortSpec) {
    assertAppliedCount(sorts.size)
    assertHasApplied(*sorts)
}

internal fun BoundSortPlan.assertAppliedCount(count: Int) =
    assertEquals(count, appliedSorts.size, "Expected $count applied sort(s), got ${appliedSorts.size}")

internal fun BoundSortPlan.assertAppliedIsEmpty() = assertAppliedCount(0)

// endregion

// region ignoredSorts

internal fun BoundSortPlan.assertHasIgnored(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, ignoredSorts.firstOrNull { s -> s.field == it.field }) }

internal fun BoundSortPlan.assertHasExactlyIgnored(vararg sorts: SortSpec) {
    assertIgnoredCount(sorts.size)
    assertHasIgnored(*sorts)
}

internal fun BoundSortPlan.assertIgnoredCount(count: Int) =
    assertEquals(count, ignoredSorts.size, "Expected $count ignored sort(s), got ${ignoredSorts.size}")

internal fun BoundSortPlan.assertIgnoredIsEmpty() = assertIgnoredCount(0)

// endregion

// region fields

internal fun BoundSortPlan.assertHasBound(sort: SortSpec, field: SortField<*>) =
    assertBoundField(sort, field, fields.firstOrNull { it.sort.field == sort.field })

internal fun BoundSortPlan.assertHasExactlyBound(vararg entries: Pair<SortSpec, SortField<*>>) {
    assertBoundCount(entries.size)
    entries.forEach { (sort, field) -> assertHasBound(sort, field) }
}

internal fun BoundSortPlan.assertBoundCount(count: Int) =
    assertEquals(count, fields.size, "Expected $count bound field(s), got ${fields.size}")

internal fun BoundSortPlan.assertBoundIsEmpty() = assertBoundCount(0)

// endregion
