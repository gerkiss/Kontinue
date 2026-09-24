package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.SortSpec

// region sorts

fun PageRequest.assertSortAt(index: Int, sort: SortSpec) = sorts.assertSortAt(index, sort)

fun PageRequest.assertSortCount(count: Int) = sorts.assertSortCount(count)

// endregion
