package io.github.gerkiss.kontinue.core

public interface SortFieldLookupResolver {
    public fun resolve(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): SortFieldLookup
}

public object DefaultSortFieldLookupResolver : SortFieldLookupResolver {

    override fun resolve(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): SortFieldLookup {
        val resolvedFields = buildList {
            for (sortSpec in normalizedSorts) {
                val sortField = registries.firstNotNullOfOrNull { it.lookupField(sortSpec.field) }

                if (sortField == null) {
                    when (config.unsupportedSortFieldPolicy) {
                        UnsupportedSortFieldPolicy.ERROR ->
                            throw InvalidSortException("Unsupported sort field: '${sortSpec.field}'")

                        UnsupportedSortFieldPolicy.IGNORE -> Unit
                    }
                } else if (sortField.reference.isNullable && !config.nullSortEnabled) {
                    throw InvalidSortException("Sorting by nullable field '${sortSpec.field}' is disabled by configuration")
                } else {
                    add(ResolvedSortField(sort = sortSpec, field = sortField))
                }
            }
        }
        return SortFieldLookup(normalizedSorts = normalizedSorts, resolvedFields = resolvedFields)
    }
}