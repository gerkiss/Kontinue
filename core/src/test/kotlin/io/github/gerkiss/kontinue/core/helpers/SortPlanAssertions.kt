package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortPlan
import io.github.gerkiss.kontinue.core.SortSpec

// region normalizedSorts

internal fun SortPlan.assertHasNormalized(vararg sorts: SortSpec) = normalizedSorts.assertHasSorts(*sorts)

internal fun SortPlan.assertHasExactlyNormalized(vararg sorts: SortSpec) =
    normalizedSorts.assertHasExactlySorts(*sorts, label = "normalized sort")

internal fun SortPlan.assertNormalizedAt(index: Int, sort: SortSpec) = normalizedSorts.assertSortAt(index, sort)

internal fun SortPlan.assertNormalizedCount(count: Int) = normalizedSorts.assertSortCount(count, "normalized sort")

internal fun SortPlan.assertNormalizedIsEmpty() = assertNormalizedCount(0)

// endregion

// region addedSorts

internal fun SortPlan.assertHasAdded(vararg sorts: SortSpec) = addedSorts.assertHasSorts(*sorts)

internal fun SortPlan.assertHasExactlyAdded(vararg sorts: SortSpec) =
    addedSorts.assertHasExactlySorts(*sorts, label = "added sort")

internal fun SortPlan.assertAddedCount(count: Int) = addedSorts.assertSortCount(count, "added sort")

internal fun SortPlan.assertAddedIsEmpty() = assertAddedCount(0)

// endregion

// region removedSorts

internal fun SortPlan.assertHasRemoved(vararg sorts: SortSpec) = removedSorts.assertHasSorts(*sorts)

internal fun SortPlan.assertHasExactlyRemoved(vararg sorts: SortSpec) =
    removedSorts.assertHasExactlySorts(*sorts, label = "removed sort")

internal fun SortPlan.assertRemovedCount(count: Int) = removedSorts.assertSortCount(count, "removed sort")

internal fun SortPlan.assertRemovedIsEmpty() = assertRemovedCount(0)

// endregion
