package me.gkiss01.pagination.core.stubs

import me.gkiss01.pagination.core.*

internal fun sortFieldLookupResolverStub(
    block: SortFieldLookupResolverStub.() -> Unit = {}
): SortFieldLookupResolverStub = SortFieldLookupResolverStub().apply(block)

internal class SortFieldLookupResolverStub(
    var onResolve: (PaginationConfig, List<SortFieldRegistry>, List<SortSpec>) -> SortFieldLookup = { _, _, _ ->
        error("SortFieldLookupResolverStub.onResolve was not configured")
    }
) : SortFieldLookupResolver {

    override fun resolve(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): SortFieldLookup = onResolve(config, registries, normalizedSorts)
}