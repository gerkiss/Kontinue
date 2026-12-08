package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.ScreenedSorts
import io.github.gerkiss.kontinue.core.SortSpec

// region supported

fun ScreenedSorts.assertHasSupported(vararg sorts: SortSpec) = supported.assertHasSorts(*sorts)

fun ScreenedSorts.assertHasOnlySupported(vararg sorts: SortSpec) =
    supported.assertHasOnlySorts(*sorts, label = "supported sort")

fun ScreenedSorts.assertHasOnlySupportedInOrder(vararg sorts: SortSpec) =
    supported.assertHasOnlySortsInOrder(*sorts, label = "supported sort")

fun ScreenedSorts.assertSupportedCount(count: Int) = supported.assertSortCount(count, "supported sort")

// endregion

// region ignored

fun ScreenedSorts.assertHasOnlyIgnored(vararg sorts: SortSpec) =
    ignored.assertHasOnlySorts(*sorts, label = "ignored sort")

fun ScreenedSorts.assertHasOnlyIgnoredInOrder(vararg sorts: SortSpec) =
    ignored.assertHasOnlySortsInOrder(*sorts, label = "ignored sort")

fun ScreenedSorts.assertIgnoredCount(count: Int) = ignored.assertSortCount(count, "ignored sort")

// endregion

// region duplicates

fun ScreenedSorts.assertHasOnlyDuplicates(vararg sorts: SortSpec) =
    duplicates.assertHasOnlySorts(*sorts, label = "duplicate sort")

fun ScreenedSorts.assertHasOnlyDuplicatesInOrder(vararg sorts: SortSpec) =
    duplicates.assertHasOnlySortsInOrder(*sorts, label = "duplicate sort")

fun ScreenedSorts.assertDuplicatesCount(count: Int) = duplicates.assertSortCount(count, "duplicate sort")

// endregion
