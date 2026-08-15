package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.*

fun sortFieldLookupResolverStub(
    block: SortFieldLookupResolverStub.() -> Unit = {}
): SortFieldLookupResolverStub = SortFieldLookupResolverStub().apply(block)

class SortFieldLookupResolverStub(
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