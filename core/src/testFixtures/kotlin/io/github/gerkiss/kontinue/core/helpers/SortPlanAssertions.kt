package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortPlan
import io.github.gerkiss.kontinue.core.SortSpec

// region applied

fun SortPlan.assertHasApplied(vararg sorts: SortSpec) = applied.assertHasSorts(*sorts)

fun SortPlan.assertHasOnlyApplied(vararg sorts: SortSpec) =
    applied.assertHasOnlySorts(*sorts, label = "applied sort")

fun SortPlan.assertHasOnlyAppliedInOrder(vararg sorts: SortSpec) =
    applied.assertHasOnlySortsInOrder(*sorts, label = "applied sort")

fun SortPlan.assertAppliedAt(index: Int, sort: SortSpec) = applied.assertSortAt(index, sort)

fun SortPlan.assertAppliedCount(count: Int) = applied.assertSortCount(count, "applied sort")

// endregion

// region added

fun SortPlan.assertHasAdded(vararg sorts: SortSpec) = added.assertHasSorts(*sorts)

fun SortPlan.assertHasOnlyAdded(vararg sorts: SortSpec) =
    added.assertHasOnlySorts(*sorts, label = "added sort")

fun SortPlan.assertHasOnlyAddedInOrder(vararg sorts: SortSpec) =
    added.assertHasOnlySortsInOrder(*sorts, label = "added sort")

fun SortPlan.assertAddedAt(index: Int, sort: SortSpec) = added.assertSortAt(index, sort)

fun SortPlan.assertAddedCount(count: Int) = added.assertSortCount(count, "added sort")

// endregion

// region removed

fun SortPlan.assertHasRemoved(vararg sorts: SortSpec) = removed.assertHasSorts(*sorts)

fun SortPlan.assertHasOnlyRemoved(vararg sorts: SortSpec) =
    removed.assertHasOnlySorts(*sorts, label = "removed sort")

fun SortPlan.assertHasOnlyRemovedInOrder(vararg sorts: SortSpec) =
    removed.assertHasOnlySortsInOrder(*sorts, label = "removed sort")

fun SortPlan.assertRemovedAt(index: Int, sort: SortSpec) = removed.assertSortAt(index, sort)

fun SortPlan.assertRemovedCount(count: Int) = removed.assertSortCount(count, "removed sort")

// endregion
