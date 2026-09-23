package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.cursor.DefaultSortCursorSerializer

/**
 * The policies one set of paginated queries runs under: how a request is read, and what a cursor
 * token looks like.
 *
 * This is a cheap, stateless value, not a singleton to be shared across the whole application.
 * Make as many as you have cursor formats — one per endpoint, or even one per request when the
 * token depends on something only the request knows, such as a per-tenant signing key:
 *
 * ```kotlin
 * val pagination = Pagination(config, cursorSerializer = SignedCursorSerializer(tenantKey(call)))
 * ```
 *
 * That is deliberately the only way to vary the serializer, and it is why neither
 * [normalizeRequest] nor the framework integrations take one per call. A cursor is written by
 * [cursorSerializer] and has to be read back by the same one, and holding the two ends together
 * in a single object is what makes them impossible to mismatch.
 *
 * @param config Page-size, sort and null-ordering policy
 * @param sortParser Reads the request's sort values, for a convention other than `field,direction`
 * @param cursorSerializer Turns a cursor into a token and back, for both directions of a page
 */
public class Pagination(
    public val config: PaginationConfig = PaginationConfig(),
    public val sortParser: SortParser = DefaultSortParser,
    public val cursorSerializer: SortCursorSerializer = DefaultSortCursorSerializer
) {
    private val normalizer = PageRequestNormalizer(
        config = config,
        sortParser = sortParser,
        cursorSerializer = cursorSerializer
    )

    public fun normalizeRequest(request: RawPageRequest): PageRequest =
        normalizer.normalize(request)
}
