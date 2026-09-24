package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.SortSpec

// region sorts

internal fun PageRequest.assertSortAt(index: Int, sort: SortSpec) = sorts.assertSortAt(index, sort)

internal fun PageRequest.assertSortCount(count: Int) = sorts.assertSortCount(count)

// endregion
