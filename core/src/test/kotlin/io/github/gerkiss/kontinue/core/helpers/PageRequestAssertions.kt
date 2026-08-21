package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.SortSpec

// region sorts

internal fun PageRequest.assertHasSort(vararg sorts: SortSpec) = this.sorts.assertHasSorts(*sorts)

internal fun PageRequest.assertHasExactlySort(vararg sorts: SortSpec) = this.sorts.assertHasExactlySorts(*sorts)

internal fun PageRequest.assertSortAt(index: Int, sort: SortSpec) = sorts.assertSortAt(index, sort)

internal fun PageRequest.assertSortCount(count: Int) = sorts.assertSortCount(count)

internal fun PageRequest.assertSortIsEmpty() = assertSortCount(0)

// endregion
