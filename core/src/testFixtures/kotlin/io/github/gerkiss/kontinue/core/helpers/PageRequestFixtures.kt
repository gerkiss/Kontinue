package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest

fun rawRequest(
    pageSize: String? = null,
    cursor: String? = null,
    sorts: List<String> = emptyList()
): RawPageRequest = RawPageRequest(pageSize = pageSize, cursor = cursor, sorts = sorts)

/** The page request this pagination reads out of the given query parameters. */
fun Pagination.request(
    pageSize: String? = null,
    cursor: String? = null,
    sorts: List<String> = emptyList()
): PageRequest = normalizeRequest(rawRequest(pageSize = pageSize, cursor = cursor, sorts = sorts))
