package me.gkiss01.pagination.core

import me.gkiss01.pagination.core.cursor.DefaultSortCursorCodec

class Pagination(
    val config: PaginationConfig = PaginationConfig(),
    val cursorCodec: SortCursorCodec = DefaultSortCursorCodec
) {
    private val normalizer = PageRequestNormalizer(
        config = config,
        cursorCodec = cursorCodec
    )

    fun normalizeRequest(request: RawPageRequest): PageRequest =
        normalizer.normalize(request)
}