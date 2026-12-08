package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.DuplicateSortPolicy
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.UnlimitedPageSizePolicy
import io.github.gerkiss.kontinue.core.UnsupportedSortFieldPolicy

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
    var predicateMode: PredicateMode = defaults.predicateMode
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
        predicateMode = predicateMode,
        cursorVersion = cursorVersion
    )
}

fun paginationConfig(block: PaginationConfigBuilder.() -> Unit) = PaginationConfigBuilder().apply(block).build()
fun paginationConfig() = paginationConfig {}
