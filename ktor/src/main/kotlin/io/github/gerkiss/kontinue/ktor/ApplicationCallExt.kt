package io.github.gerkiss.kontinue.ktor

import io.ktor.server.application.*
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.PageRequestNormalizer
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest

public fun ApplicationCall.pageRequest(pagination: Pagination): PageRequest =
    pagination.normalizeRequest(rawPageRequest())

internal fun ApplicationCall.pageRequest(normalizer: PageRequestNormalizer): PageRequest =
    normalizer.normalize(rawPageRequest())

private fun ApplicationCall.rawPageRequest(): RawPageRequest {
    val params = request.queryParameters

    return RawPageRequest(
        pageSize = params["limit"],
        cursor = params["cursor"],
        sorts = params.getAll("sort").orEmpty()
    )
}