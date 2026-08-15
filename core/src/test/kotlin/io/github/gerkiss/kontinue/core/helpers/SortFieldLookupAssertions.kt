package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.ResolvedSortField
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldLookup
import io.github.gerkiss.kontinue.core.SortSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region helpers

private fun assertResolvedField(sort: SortSpec, field: SortField<*>, actual: ResolvedSortField<*>?) {
    assertNotNull(actual, "Expected resolved field '${sort.field}' to be present, but it was not found")
    assertEquals(sort, actual.sort, "Resolved field '${sort.field}' sort mismatch")
    assertEquals(field, actual.field, "Resolved field '${sort.field}' field mismatch")
}

// endregion

// region normalizedSorts

internal fun SortFieldLookup.assertHasNormalized(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, normalizedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun SortFieldLookup.assertHasExactlyNormalized(vararg sorts: SortSpec) {
    assertNormalizedCount(sorts.size)
    assertHasNormalized(*sorts)
}

internal fun SortFieldLookup.assertNormalizedCount(count: Int) =
    assertEquals(count, normalizedSorts.size, "Expected $count normalized sort(s), got ${normalizedSorts.size}")

internal fun SortFieldLookup.assertNormalizedIsEmpty() = assertNormalizedCount(0)

// endregion

// region appliedSorts

internal fun SortFieldLookup.assertHasApplied(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, appliedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun SortFieldLookup.assertHasExactlyApplied(vararg sorts: SortSpec) {
    assertAppliedCount(sorts.size)
    assertHasApplied(*sorts)
}

internal fun SortFieldLookup.assertAppliedCount(count: Int) =
    assertEquals(count, appliedSorts.size, "Expected $count applied sort(s), got ${appliedSorts.size}")

internal fun SortFieldLookup.assertAppliedIsEmpty() = assertAppliedCount(0)

// endregion

// region ignoredSorts

internal fun SortFieldLookup.assertHasIgnored(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, ignoredSorts.firstOrNull { s -> s.field == it.field }) }

internal fun SortFieldLookup.assertHasExactlyIgnored(vararg sorts: SortSpec) {
    assertIgnoredCount(sorts.size)
    assertHasIgnored(*sorts)
}

internal fun SortFieldLookup.assertIgnoredCount(count: Int) =
    assertEquals(count, ignoredSorts.size, "Expected $count ignored sort(s), got ${ignoredSorts.size}")

internal fun SortFieldLookup.assertIgnoredIsEmpty() = assertIgnoredCount(0)

// endregion

// region resolvedFields

internal fun SortFieldLookup.assertHasResolved(sort: SortSpec, field: SortField<*>) =
    assertResolvedField(sort, field, resolvedFields.firstOrNull { it.sort.field == sort.field })

internal fun SortFieldLookup.assertHasExactlyResolved(vararg entries: Pair<SortSpec, SortField<*>>) {
    assertResolvedCount(entries.size)
    entries.forEach { (sort, field) -> assertHasResolved(sort, field) }
}

internal fun SortFieldLookup.assertResolvedCount(count: Int) =
    assertEquals(count, resolvedFields.size, "Expected $count resolved field(s), got ${resolvedFields.size}")

internal fun SortFieldLookup.assertResolvedIsEmpty() = assertResolvedCount(0)

// endregion