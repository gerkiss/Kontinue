package io.github.gerkiss.kontinue.core

/**
 * A page request as it arrived, before anything has been read out of it.
 *
 * Every part is text, because that is what a transport carries and because a malformed value has to
 * survive as far as [Pagination.normalizeRequest], which is the one place that decides what to do
 * about it. A framework integration builds one of these from whatever a request looks like on its
 * side — see `pageRequest` in the Ktor module.
 *
 * @param pageSize The page size the client asked for, or null to take
 * [PaginationConfig.defaultPageSize]
 * @param cursor A token from a previous page's [Page.nextCursor], or null for a first page. Blank
 * is read as null, so a transport that sends empty parameters need not strip them.
 * @param sorts The sort values as the client wrote them, in the order they arrived. How one value
 * is read into a field and a direction is the [SortParser]'s business, and a single value is free
 * to carry more than one sort.
 */
public data class RawPageRequest(
    val pageSize: String?,
    val cursor: String?,
    val sorts: List<String>
)
