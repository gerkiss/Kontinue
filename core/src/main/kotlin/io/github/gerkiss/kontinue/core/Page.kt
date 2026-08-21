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