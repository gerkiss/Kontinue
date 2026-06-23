package me.gkiss01.pagination.core

import me.gkiss01.pagination.core.cursor.DefaultSortCursorCodec

public class Pagination(
    public val config: PaginationConfig = PaginationConfig(),
    public val cursorCodec: SortCursorCodec = DefaultSortCursorCodec
) {
    private val normalizer: PageRequestNormalizer = DefaultPageRequestNormalizer(
        config = config,
        cursorCodec = cursorCodec
    )

    public fun normalizeRequest(request: RawPageRequest): PageRequest =
        normalizer.normalize(request)
}