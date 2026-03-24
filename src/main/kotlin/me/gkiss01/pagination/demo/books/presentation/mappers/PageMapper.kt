package me.gkiss01.pagination.demo.books.presentation.mappers

import me.gkiss01.pagination.core.Page
import me.gkiss01.pagination.core.PageMetadata
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.demo.books.presentation.dto.PageMetadataResponse
import me.gkiss01.pagination.demo.books.presentation.dto.PageResponse

fun <T, K> Page<T>.toPageResponse(
    mapper: (T) -> K
): PageResponse<K> = PageResponse(
    items = items.map(mapper),
    itemsCount = items.count(),
    nextCursor = nextCursor,
    metadata = metadata.toPageMetadataResponse()
)

fun PageMetadata.toPageMetadataResponse() = PageMetadataResponse(
    removedSorts = removedSorts.map { it.asString() },
    addedSorts = addedSorts.map { it.asString() },
    appliedSorts = appliedSorts.map { it.asString() },
    ignoredSorts = ignoredSorts.map { it.asString() }
)

private fun SortSpec.asString(): String = "$field,${direction.value}:${pivotValue ?: ""}"