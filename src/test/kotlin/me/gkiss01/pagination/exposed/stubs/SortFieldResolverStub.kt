package me.gkiss01.pagination.exposed.stubs

import me.gkiss01.pagination.core.PaginationConfig
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.exposed.SortFieldRegistry
import me.gkiss01.pagination.exposed.SortFieldResolution
import me.gkiss01.pagination.exposed.SortFieldResolver

internal fun sortFieldResolverStub(
    block: SortFieldResolverStub.() -> Unit = {}
): SortFieldResolverStub = SortFieldResolverStub().apply(block)

internal class SortFieldResolverStub(
    var onResolve: (PaginationConfig, List<SortFieldRegistry>, List<SortSpec>) -> SortFieldResolution = { _, _, _ ->
        error("SortFieldResolverStub.onResolve was not configured")
    }
) : SortFieldResolver {

    override fun resolve(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): SortFieldResolution = onResolve(config, registries, normalizedSorts)
}

