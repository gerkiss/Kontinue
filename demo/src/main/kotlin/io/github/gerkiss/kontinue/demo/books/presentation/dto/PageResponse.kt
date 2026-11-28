package io.github.gerkiss.kontinue.demo.books.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class PageResponse<T>(
    val items: List<T>,
    val itemsCount: Int,
    val nextCursor: String?,
    val metadata: PageMetadataResponse?
)

@Serializable
data class PageMetadataResponse(
    val appliedSorts: List<String>,
    val addedSorts: List<String>,
    val removedSorts: List<String>,
    val ignoredSorts: List<String>,
    val duplicateSorts: List<String>
)
