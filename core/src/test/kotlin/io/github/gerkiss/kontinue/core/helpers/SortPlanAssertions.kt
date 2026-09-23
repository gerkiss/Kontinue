package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortPlan
import io.github.gerkiss.kontinue.core.SortSpec

// region applied

internal fun SortPlan.assertHasApplied(vararg sorts: SortSpec) = applied.assertHasSorts(*sorts)

internal fun SortPlan.assertHasExactlyApplied(vararg sorts: SortSpec) =
    applied.assertHasExactlySorts(*sorts, label = "applied sort")

internal fun SortPlan.assertAppliedAt(index: Int, sort: SortSpec) = applied.assertSortAt(index, sort)

internal fun SortPlan.assertAppliedCount(count: Int) = applied.assertSortCount(count, "applied sort")

internal fun SortPlan.assertAppliedIsEmpty() = assertAppliedCount(0)

// endregion

// region added

internal fun SortPlan.assertHasAdded(vararg sorts: SortSpec) = added.assertHasSorts(*sorts)

internal fun SortPlan.assertHasExactlyAdded(vararg sorts: SortSpec) =
    added.assertHasExactlySorts(*sorts, label = "added sort")

internal fun SortPlan.assertAddedAt(index: Int, sort: SortSpec) = added.assertSortAt(index, sort)

internal fun SortPlan.assertAddedCount(count: Int) = added.assertSortCount(count, "added sort")

internal fun SortPlan.assertAddedIsEmpty() = assertAddedCount(0)

// endregion

// region removed

internal fun SortPlan.assertHasRemoved(vararg sorts: SortSpec) = removed.assertHasSorts(*sorts)

internal fun SortPlan.assertHasExactlyRemoved(vararg sorts: SortSpec) =
    removed.assertHasExactlySorts(*sorts, label = "removed sort")

internal fun SortPlan.assertRemovedAt(index: Int, sort: SortSpec) = removed.assertSortAt(index, sort)

internal fun SortPlan.assertRemovedCount(count: Int) = removed.assertSortCount(count, "removed sort")

internal fun SortPlan.assertRemovedIsEmpty() = assertRemovedCount(0)

// endregion
