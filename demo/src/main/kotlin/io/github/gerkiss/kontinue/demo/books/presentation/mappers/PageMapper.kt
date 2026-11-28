package io.github.gerkiss.kontinue.demo.books.presentation.mappers

import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageMetadata
import io.github.gerkiss.kontinue.core.SortSpec
import io.github.gerkiss.kontinue.demo.books.presentation.dto.PageMetadataResponse
import io.github.gerkiss.kontinue.demo.books.presentation.dto.PageResponse

fun <T, K> Page<T>.toPageResponse(
    mapper: (T) -> K
): PageResponse<K> = PageResponse(
    items = items.map(mapper),
    itemsCount = items.count(),
    nextCursor = nextCursor,
    metadata = metadata.toPageMetadataResponse()
)

fun PageMetadata.toPageMetadataResponse() = PageMetadataResponse(
    appliedSorts = appliedSorts.map { it.asString() },
    addedSorts = addedSorts.map { it.asString() },
    removedSorts = removedSorts.map { it.asString() },
    ignoredSorts = ignoredSorts.map { it.asString() },
    duplicateSorts = duplicateSorts.map { it.asString() }
)

private fun SortSpec.asString(): String = "$field,${direction.value}:${pivotValue ?: ""}"
