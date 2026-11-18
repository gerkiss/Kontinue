package io.github.gerkiss.kontinue.ktor

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.ktor.server.application.ApplicationCall

/**
 * Reads this call's query parameters into a page request [pagination] has validated.
 *
 * The parameters are `limit`, `cursor` and `sort`. Only `sort` may appear more than once, and the
 * order it appears in is the order the query sorts by, so `?sort=title,desc&sort=id` asks for
 * descending titles broken by ascending ids. An empty `cursor` or `sort` is read as if it had not
 * been sent; an empty `limit` is not a page size and is rejected.
 *
 * Failures come out as [io.github.gerkiss.kontinue.core.PaginationException], which an application
 * is expected to answer with a client error — through a `StatusPages` handler, typically.
 */
public fun ApplicationCall.pageRequest(pagination: Pagination): PageRequest =
    pagination.normalizeRequest(rawPageRequest())

/** The call's `limit`, `cursor` and `sort` query parameters, not yet read. */
internal fun ApplicationCall.rawPageRequest(): RawPageRequest {
    val params = request.queryParameters

    return RawPageRequest(
        pageSize = params["limit"],
        cursor = params["cursor"],
        sorts = params.getAll("sort").orEmpty()
    )
}
