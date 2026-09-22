package io.github.gerkiss.kontinue.core

public data class Page<T>(
    val items: List<T>,
    val nextCursor: String?,
    val metadata: PageMetadata
)

/**
 * What happened to the sorts the client asked for, so that a client can tell why the returned order
 * is not the one it requested.
 *
 * Take a table whose registry exposes `title` and `score`, with `id` as its tie-breaker. A request
 * for `unknown, title, id, score` comes back as:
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
 * change the order, so it is removed. Had the client left `id` out, it would appear in both
 * [appliedSorts] and [addedSorts].
 *
 * The four account for the request in full:
 *
 * ```
 * requested = (appliedSorts - addedSorts) + removedSorts + ignoredSorts
 * ```
 *
 * A name comes back qualified with the table it resolved to. [ignoredSorts] is the exception and
 * keeps what the client wrote, because no registry could qualify it.
 *
 * @param removedSorts Requested sorts dropped because they follow the tie-breaker, where they can
 * no longer affect the order
 * @param addedSorts Tie-breaker components appended because the client did not request them
 * @param appliedSorts The sorts that actually reached the ORDER BY clause
 * @param ignoredSorts Requested sorts whose field is not registered, dropped because
 * [PaginationConfig.unsupportedSortFieldPolicy] allows it
 */
public data class PageMetadata(
    val removedSorts: List<SortSpec>,
    val addedSorts: List<SortSpec>,
    val appliedSorts: List<SortSpec>,
    val ignoredSorts: List<SortSpec>
)