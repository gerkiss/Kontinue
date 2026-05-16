package me.gkiss01.pagination.core

import me.gkiss01.pagination.core.cursor.DefaultSortCursorCodec

class Pagination(
    val config: PaginationConfig = PaginationConfig(),
    val cursorCodec: SortCursorCodec = DefaultSortCursorCodec
) {
    internal constructor(
        config: PaginationConfig,
        cursorCodec: SortCursorCodec,
        normalizer: PageRequestNormalizer
    ) : this(config, cursorCodec) {
        this.normalizer = normalizer
    }

    internal var normalizer: PageRequestNormalizer = DefaultPageRequestNormalizer(
        config = config,
        cursorCodec = cursorCodec
    )
        private set

    fun normalizeRequest(request: RawPageRequest): PageRequest =
        normalizer.normalize(request)
}