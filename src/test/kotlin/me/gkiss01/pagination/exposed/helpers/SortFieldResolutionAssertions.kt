package me.gkiss01.pagination.exposed.helpers

import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.core.helpers.assertSort
import me.gkiss01.pagination.exposed.ResolvedSortSpec
import me.gkiss01.pagination.exposed.SortField
import me.gkiss01.pagination.exposed.SortFieldResolution
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region helpers

private fun assertResolvedSort(sort: SortSpec, field: SortField<*>, actual: ResolvedSortSpec<*>?) {
    assertNotNull(actual, "Expected resolved sort '${sort.field}' to be present, but it was not found")
    assertEquals(sort.direction, actual.direction, "Resolved sort '${sort.field}' direction mismatch")
    assertEquals(sort.pivotValue, actual.sort.pivotValue, "Resolved sort '${sort.field}' pivotValue mismatch")
    assertEquals(field.column, actual.column, "Resolved sort '${sort.field}' column mismatch")
    assertEquals(field.mapper, actual.mapper, "Resolved sort '${sort.field}' mapper mismatch")
}

// endregion

// region normalizedSorts

internal fun SortFieldResolution.assertHasNormalized(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, normalizedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun SortFieldResolution.assertHasExactlyNormalized(vararg sorts: SortSpec) {
    assertNormalizedCount(sorts.size)
    assertHasNormalized(*sorts)
}

internal fun SortFieldResolution.assertNormalizedCount(count: Int) =
    assertEquals(count, normalizedSorts.size, "Expected $count normalized sort(s), got ${normalizedSorts.size}")

internal fun SortFieldResolution.assertNormalizedIsEmpty() = assertNormalizedCount(0)

// endregion

// region appliedSorts

internal fun SortFieldResolution.assertHasApplied(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, appliedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun SortFieldResolution.assertHasExactlyApplied(vararg sorts: SortSpec) {
    assertAppliedCount(sorts.size)
    assertHasApplied(*sorts)
}

internal fun SortFieldResolution.assertAppliedCount(count: Int) =
    assertEquals(count, appliedSorts.size, "Expected $count applied sort(s), got ${appliedSorts.size}")

internal fun SortFieldResolution.assertAppliedIsEmpty() = assertAppliedCount(0)

// endregion

// region ignoredSorts

internal fun SortFieldResolution.assertHasIgnored(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, ignoredSorts.firstOrNull { s -> s.field == it.field }) }

internal fun SortFieldResolution.assertHasExactlyIgnored(vararg sorts: SortSpec) {
    assertIgnoredCount(sorts.size)
    assertHasIgnored(*sorts)
}

internal fun SortFieldResolution.assertIgnoredCount(count: Int) =
    assertEquals(count, ignoredSorts.size, "Expected $count ignored sort(s), got ${ignoredSorts.size}")

internal fun SortFieldResolution.assertIgnoredIsEmpty() = assertIgnoredCount(0)

// endregion

// region resolvedSorts

internal fun SortFieldResolution.assertHasResolved(sort: SortSpec, field: SortField<*>) =
    assertResolvedSort(sort, field, resolvedSorts.firstOrNull { it.field == sort.field })

internal fun SortFieldResolution.assertHasExactlyResolved(vararg entries: Pair<SortSpec, SortField<*>>) {
    assertResolvedCount(entries.size)
    entries.forEach { (sort, field) -> assertHasResolved(sort, field) }
}

internal fun SortFieldResolution.assertResolvedCount(count: Int) =
    assertEquals(count, resolvedSorts.size, "Expected $count resolved sort(s), got ${resolvedSorts.size}")

internal fun SortFieldResolution.assertResolvedIsEmpty() = assertResolvedCount(0)

// endregion