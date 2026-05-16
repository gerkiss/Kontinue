package me.gkiss01.pagination.ktor

import io.ktor.server.application.*
import me.gkiss01.pagination.core.PageRequest
import me.gkiss01.pagination.core.PageRequestNormalizer
import me.gkiss01.pagination.core.Pagination
import me.gkiss01.pagination.core.RawPageRequest

fun ApplicationCall.pageRequest(pagination: Pagination): PageRequest =
    pageRequest(pagination.normalizer)

internal fun ApplicationCall.pageRequest(normalizer: PageRequestNormalizer): PageRequest {
    val params = request.queryParameters

    val rawRequest = RawPageRequest(
        pageSize = params["limit"],
        cursor = params["cursor"],
        sorts = params.getAll("sort").orEmpty()
    )

    return normalizer.normalize(rawRequest)
}