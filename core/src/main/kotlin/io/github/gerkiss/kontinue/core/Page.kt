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
 * Every sort the request still carried lands in exactly one of [appliedSorts], [removedSorts] and
 * [ignoredSorts]. [addedSorts] runs the other way: it is a sublist of [appliedSorts], naming the
 * entries the client never asked for, and each one carries the same pivot value it has there.
 *
 * Every list is ordered: [appliedSorts] in the order the query sorts by, [addedSorts] as those
 * entries appear within it, and [removedSorts] and [ignoredSorts] in the order the client wrote
 * them.
 *
 * One thing is not accounted for. Duplicates are settled before any of this, and what
 * [PaginationConfig.duplicateSortPolicy] discards is reported nowhere: under `FIRST_WINS`, a client
 * sending `title,asc` and `title,desc` is told that `books.title,asc` was applied, and never that
 * its second sort was dropped. Only `ERROR` makes a duplicate visible, by rejecting the request.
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