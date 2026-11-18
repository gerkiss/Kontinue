package io.github.gerkiss.kontinue.core

/**
 * One page of rows, with the token that continues from it.
 *
 * @param items The page's rows, in the order the query returned them
 * @param nextCursor The token a client sends back to ask for the page after this one, or null when
 * there is no row beyond this page
 * @param metadata What became of the sorts the request asked for
 */
public data class Page<T>(
    val items: List<T>,
    val nextCursor: String?,
    val metadata: PageMetadata
)

/**
 * What happened to the sorts the client asked for, so that a client can tell why the returned order
 * is not the one it requested.
 *
 * Take a table whose registry exposes `title` and `score`, with `id` as its tie-breaker, under a
 * configuration whose [PaginationConfig.unsupportedSortFieldPolicy] is
 * [UnsupportedSortFieldPolicy.IGNORE]. A request for `unknown, title, id, score` comes back as:
 *
 * ```
 * appliedSorts = [books.title, books.id]
 * addedSorts   = []
 * removedSorts = [books.score]
 * ignoredSorts = [unknown]
 * ```
 *
 * `unknown` names no registered field, so it is ignored. `id` is the tie-breaker and the client
 * asked for it, so nothing had to be added. `score` follows the tie-breaker, past which no sort can
 * change the order, so it is removed. If the client had left `id` out, it would appear in both
 * [appliedSorts] and [addedSorts].
 *
 * Every sort the request still carried appears in exactly one of [appliedSorts], [removedSorts] and
 * [ignoredSorts]. [addedSorts] is different: it is a sublist of [appliedSorts], naming the
 * entries the client never asked for, and each one carries the same pivot value it has there.
 *
 * Every list is ordered: [appliedSorts] in the order the query sorts by, [addedSorts] as those
 * entries appear within it, and [removedSorts], [ignoredSorts] and [duplicateSorts] in the order
 * the client wrote them.
 *
 * The five account for the request in full:
 *
 * ```
 * requested = (appliedSorts - addedSorts) + removedSorts + ignoredSorts + duplicateSorts
 * ```
 *
 * A name comes back qualified with the table it resolved to. [ignoredSorts] is the exception and
 * keeps what the client wrote, because no registry could qualify it.
 *
 * @param removedSorts Requested sorts dropped because they follow the tie-breaker, where they can
 * no longer affect the order
 * @param addedSorts Tie-breaker fields appended because the client did not request them
 * @param appliedSorts The sorts that actually reached the ORDER BY clause. Each carries the cursor's
 * boundary value in [SortSpec.pivotValue], so do not send this list to clients as is.
 * @param ignoredSorts Requested sorts whose field is not registered, dropped because
 * [PaginationConfig.unsupportedSortFieldPolicy] allows it
 * @param duplicateSorts Requested sorts naming a field another sort already named, dropped because
 * [PaginationConfig.duplicateSortPolicy] allows it
 */
public data class PageMetadata(
    val removedSorts: List<SortSpec>,
    val addedSorts: List<SortSpec>,
    val appliedSorts: List<SortSpec>,
    val ignoredSorts: List<SortSpec>,
    val duplicateSorts: List<SortSpec>
)
