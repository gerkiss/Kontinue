package me.gkiss01.pagination.ktor

import io.ktor.server.application.*
import me.gkiss01.pagination.core.PageRequest
import me.gkiss01.pagination.core.PageRequestNormalizer
import me.gkiss01.pagination.core.Pagination
import me.gkiss01.pagination.core.RawPageRequest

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