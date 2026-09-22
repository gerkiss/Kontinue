package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.*

private val defaults = PaginationConfig()

class PaginationConfigBuilder {
    var defaultPageSize: Int? = defaults.defaultPageSize
    var maxPageSize: Int = defaults.maxPageSize
    var defaultSortDirection: SortDirection = defaults.defaultSortDirection
    var nullableSortFieldPolicy: NullableSortFieldPolicy = defaults.nullableSortFieldPolicy
    var nullSortOrder: NullSortOrder = defaults.nullSortOrder
    var duplicateSortPolicy: DuplicateSortPolicy = defaults.duplicateSortPolicy
    var unsupportedSortFieldPolicy: UnsupportedSortFieldPolicy = defaults.unsupportedSortFieldPolicy
    var unlimitedPageSizePolicy: UnlimitedPageSizePolicy = defaults.unlimitedPageSizePolicy
    var cursorVersion: Int = defaults.cursorVersion

    fun build() = PaginationConfig(
        defaultPageSize = defaultPageSize,
        maxPageSize = maxPageSize,
        defaultSortDirection = defaultSortDirection,
        nullableSortFieldPolicy = nullableSortFieldPolicy,
        nullSortOrder = nullSortOrder,
        duplicateSortPolicy = duplicateSortPolicy,
        unsupportedSortFieldPolicy = unsupportedSortFieldPolicy,
        unlimitedPageSizePolicy = unlimitedPageSizePolicy,
        cursorVersion = cursorVersion
    )
}

fun paginationConfig(block: PaginationConfigBuilder.() -> Unit) = PaginationConfigBuilder().apply(block).build()
fun paginationConfig() = paginationConfig {}