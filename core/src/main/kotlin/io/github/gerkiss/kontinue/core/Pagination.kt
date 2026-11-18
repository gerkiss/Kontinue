package io.github.gerkiss.kontinue.core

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
 * @param config Every policy a request is read and a page is served under: page size, sorts, null
 * ordering, predicate mode and cursor version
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

    /**
     * Reads a transport's raw request into one that has been validated against [config], with its
     * sorts parsed and its cursor decoded.
     *
     * This is everything that can be decided without a query. Which fields exist, what makes a row
     * unique, and whether the cursor matches the requested order are settled later, where the query
     * is known.
     *
     * @throws PaginationException if the page size, a sort value or the cursor token cannot be read
     * as asked for
     */
    public fun normalizeRequest(request: RawPageRequest): PageRequest =
        normalizer.normalize(request)
}
