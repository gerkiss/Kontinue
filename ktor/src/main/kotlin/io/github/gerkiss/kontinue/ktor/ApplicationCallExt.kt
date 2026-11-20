package io.github.gerkiss.kontinue.ktor

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationException
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.ktor.server.application.ApplicationCall

/**
 * Reads this call's query parameters into a [PageRequest], validated by [pagination].
 *
 * The parameters are `limit`, `cursor` and `sort`. Only `sort` may appear more than once, and the
 * order it appears in is the order the query sorts by, so `?sort=title,desc&sort=id` asks for
 * descending titles broken by ascending ids. An empty `cursor` or `sort` is read as if it had not
 * been sent; an empty `limit` is not a page size and is rejected.
 *
 * An application is expected to answer a failure with a client error — through a `StatusPages`
 * handler, typically.
 *
 * @param pagination The policies used to read and validate the parameters
 * @throws PaginationException if the page size, a sort value or the cursor token cannot be read as
 * asked for
 */
public fun ApplicationCall.pageRequest(pagination: Pagination): PageRequest =
    pagination.normalizeRequest(rawPageRequest())

/** Returns the call's `limit`, `cursor` and `sort` query parameters, not yet read. */
internal fun ApplicationCall.rawPageRequest(): RawPageRequest {
    val params = request.queryParameters

    return RawPageRequest(
        pageSize = params["limit"],
        cursor = params["cursor"],
        sorts = params.getAll("sort").orEmpty()
    )
}
