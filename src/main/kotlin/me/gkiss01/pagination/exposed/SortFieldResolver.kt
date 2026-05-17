package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidSortException
import me.gkiss01.pagination.core.PaginationConfig
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.core.UnsupportedSortFieldPolicy

internal interface SortFieldResolver {
    fun resolve(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): SortFieldResolution
}

internal object DefaultSortFieldResolver : SortFieldResolver {

    override fun resolve(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): SortFieldResolution {
        val resolvedSorts = buildList {
            for (sortSpec in normalizedSorts) {
                val sortField = registries.firstNotNullOfOrNull { it.lookupField(sortSpec.field) }
                if (sortField == null) {
                    when (config.unsupportedSortFieldPolicy) {
                        UnsupportedSortFieldPolicy.ERROR ->
                            throw InvalidSortException("Unsupported sort field: '${sortSpec.field}'")

                        UnsupportedSortFieldPolicy.IGNORE -> Unit
                    }
                } else {
                    add(resolveSortSpec(config, sortSpec, sortField))
                }
            }
        }
        return SortFieldResolution(normalizedSorts = normalizedSorts, resolvedSorts = resolvedSorts)
    }

    private fun <T : Comparable<T>> resolveSortSpec(
        config: PaginationConfig,
        sortSpec: SortSpec,
        sortField: SortField<T>
    ): ResolvedSortSpec<T> {
        if (!config.nullSortEnabled && sortField.column.columnType.nullable)
            throw InvalidSortException("Sorting by nullable field '${sortSpec.field}' is disabled by configuration")

        return ResolvedSortSpec(
            sort = sortSpec,
            column = sortField.column,
            mapper = sortField.mapper
        )
    }
}