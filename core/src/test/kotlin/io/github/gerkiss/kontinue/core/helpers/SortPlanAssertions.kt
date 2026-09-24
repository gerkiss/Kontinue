package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortPlan
import io.github.gerkiss.kontinue.core.SortSpec

// region applied

internal fun SortPlan.assertHasApplied(vararg sorts: SortSpec) = applied.assertHasSorts(*sorts)

internal fun SortPlan.assertHasExactlyApplied(vararg sorts: SortSpec) =
    applied.assertHasExactlySorts(*sorts, label = "applied sort")

internal fun SortPlan.assertAppliedAt(index: Int, sort: SortSpec) = applied.assertSortAt(index, sort)

internal fun SortPlan.assertAppliedCount(count: Int) = applied.assertSortCount(count, "applied sort")

// endregion

// region added

internal fun SortPlan.assertHasExactlyAdded(vararg sorts: SortSpec) =
    added.assertHasExactlySorts(*sorts, label = "added sort")

internal fun SortPlan.assertAddedAt(index: Int, sort: SortSpec) = added.assertSortAt(index, sort)

internal fun SortPlan.assertAddedCount(count: Int) = added.assertSortCount(count, "added sort")

// endregion

// region removed

internal fun SortPlan.assertHasExactlyRemoved(vararg sorts: SortSpec) =
    removed.assertHasExactlySorts(*sorts, label = "removed sort")

internal fun SortPlan.assertRemovedAt(index: Int, sort: SortSpec) = removed.assertSortAt(index, sort)

internal fun SortPlan.assertRemovedCount(count: Int) = removed.assertSortCount(count, "removed sort")

// endregion
