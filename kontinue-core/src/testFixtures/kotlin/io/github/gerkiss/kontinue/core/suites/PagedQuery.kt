package io.github.gerkiss.kontinue.core.suites

import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.helpers.request

/**
 * What a suite sets on one paginate call beyond the [Pagination] config, named in core terms so that
 * every adapter can translate it into its own call. A setting left at its default leaves the adapter's
 * own default in place.
 *
 * @param tieBreaker The qualified names of the fields to break ties on, in order, or null to have the
 * adapter derive the tie-breaker from the query
 */
data class PagingOptions(val tieBreaker: List<String>? = null)

/**
 * One query of a suite, as an adapter runs it: the adapter builds the query in its own terms,
 * paginates it, and reads each row into the value the suite asserts on.
 */
interface PagedQuery<T> {

    /** Returns how many rows the query holds, unpaged. */
    fun count(): Int

    /** Returns the page [request] asks for, paginated under [pagination] with [options] applied. */
    fun page(pagination: Pagination, request: PageRequest, options: PagingOptions = PagingOptions()): Page<T>
}

/**
 * Walks every page of [query] with [options] applied, following each cursor into the next request, and returns the rows in
 * the order they were visited. Repeating or skipping a row is what the tests built on this are
 * looking for, so the pages are kept small enough that several cursors have to decode. Once more rows
 * come back than [query] holds, it fails, so paging that never ends fails the test instead of hanging
 * it.
 */
fun <T> pageThrough(
    pagination: Pagination,
    query: PagedQuery<T>,
    pageSize: Int = 2,
    sorts: List<String> = emptyList(),
    options: PagingOptions = PagingOptions()
): List<T> {
    val rowCount = query.count()
    val seen = mutableListOf<T>()
    var cursor: String? = null

    do {
        val request = pagination.request(pageSize = pageSize.toString(), cursor = cursor, sorts = sorts)
        val page = query.page(pagination, request, options)

        seen += page.items
        check(seen.size <= rowCount) { "Paging returned ${seen.size} rows from a query of $rowCount." }
        cursor = page.nextCursor
    } while (cursor != null)

    return seen
}
