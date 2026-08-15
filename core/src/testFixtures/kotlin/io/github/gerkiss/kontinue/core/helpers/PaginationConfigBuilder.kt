package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.*

private val defaults = PaginationConfig()

class PaginationConfigBuilder {
    var defaultPageSize: Int? = defaults.defaultPageSize
    var maxPageSize: Int = defaults.maxPageSize
    var defaultTieBreakerField: String = defaults.defaultTieBreakerField
    var defaultSortDirection: SortDirection = defaults.defaultSortDirection
    var nullSortEnabled: Boolean = defaults.nullSortEnabled
    var nullSortOrder: NullSortOrder = defaults.nullSortOrder
    var duplicateSortPolicy: DuplicateSortPolicy = defaults.duplicateSortPolicy
    var unsupportedSortFieldPolicy: UnsupportedSortFieldPolicy = defaults.unsupportedSortFieldPolicy

    fun build() = PaginationConfig(
        defaultPageSize = defaultPageSize,
        maxPageSize = maxPageSize,
        defaultTieBreakerField = defaultTieBreakerField,
        defaultSortDirection = defaultSortDirection,
        nullSortEnabled = nullSortEnabled,
        nullSortOrder = nullSortOrder,
        duplicateSortPolicy = duplicateSortPolicy,
        unsupportedSortFieldPolicy = unsupportedSortFieldPolicy
    )
}

fun paginationConfig(block: PaginationConfigBuilder.() -> Unit) = PaginationConfigBuilder().apply(block).build()
fun paginationConfig() = paginationConfig {}