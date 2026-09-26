package io.github.gerkiss.kontinue.core

internal class PageRequestNormalizer(
    val config: PaginationConfig,
    val sortParser: SortParser,
    val cursorSerializer: SortCursorSerializer
) {

    fun normalize(request: RawPageRequest): PageRequest = PageRequest(
        pageSize = parsePageSize(request.pageSize),
        sorts = sortParser.parse(config, request.sorts),
        cursor = parseCursor(request.cursor)
    )

    private fun parsePageSize(raw: String?): Int {
        val pageSize = when {
            raw == null -> config.defaultPageSize ?: config.maxPageSize
            else -> raw.toIntOrNull()
                ?: throw InvalidPageSizeException("pageSize must be a valid integer, got: '$raw'.")
        }

        val minimum = if (config.unlimitedPageSizePolicy == UnlimitedPageSizePolicy.ALLOW) 0 else 1

        if (pageSize < minimum) {
            throw InvalidPageSizeException("pageSize must be >= $minimum, got: $pageSize.")
        }

        return pageSize.coerceAtMost(config.maxPageSize)
    }

    /**
     * A cursor is only readable by the configuration that issued it, so a token whose version does
     * not match [PaginationConfig.cursorVersion] is rejected outright rather than decoded: its
     * anchors were written under rules this configuration no longer follows.
     */
    @Suppress("TooGenericExceptionCaught") // A port's serializer may throw anything; only Error passes.
    private fun parseCursor(raw: String?): SortCursor? {
        val token = raw?.takeIf { it.isNotBlank() } ?: return null
        val cursor = try {
            cursorSerializer.deserialize(token)
        } catch (e: Exception) {
            throw InvalidCursorException(UNREADABLE_CURSOR, cause = e)
        } ?: throw InvalidCursorException(UNREADABLE_CURSOR)

        if (cursor.version != config.cursorVersion) {
            throw InvalidCursorException(
                "Cursor was issued under version ${cursor.version}, but this configuration reads " +
                    "version ${config.cursorVersion}. Tokens from before the change must be discarded."
            )
        }

        return cursor
    }

    private companion object {
        const val UNREADABLE_CURSOR =
            "Cursor token could not be read. It was not produced by this serializer, or it has been altered."
    }
}
