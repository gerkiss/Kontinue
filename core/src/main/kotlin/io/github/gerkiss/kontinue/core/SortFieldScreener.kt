package io.github.gerkiss.kontinue.core

/**
 * The requested sorts this query is willing to serve, and the ones it drops.
 *
 * @param supported The sorts that name a field the query exposes, in the order they were requested
 * @param ignored The sorts dropped because their field is not registered
 */
public data class ScreenedSorts(
    val supported: List<SortSpec>,
    val ignored: List<SortSpec>
)

/**
 * Decides which of the client's sorts a query may order by, before any plan is made of them.
 *
 * This runs ahead of [SortPlanBuilder] on purpose. The plan appends the tie-breaker and drops
 * whatever follows it, so a sort screened out later would be judged by where it happened to sit in
 * the request rather than by whether the query knows it at all.
 */
public interface SortFieldScreener {
    public fun screen(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): ScreenedSorts
}

public object DefaultSortFieldScreener : SortFieldScreener {

    override fun screen(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): ScreenedSorts {
        val supported = mutableListOf<SortSpec>()
        val ignored = mutableListOf<SortSpec>()

        for (sort in sorts) {
            val field = registries.firstNotNullOfOrNull { it.lookupField(sort.field) }

            if (field == null) {
                when (config.unsupportedSortFieldPolicy) {
                    UnsupportedSortFieldPolicy.ERROR ->
                        throw InvalidSortException("Unsupported sort field: '${sort.field}'")

                    UnsupportedSortFieldPolicy.IGNORE -> ignored += sort
                }
            } else if (field.reference.isNullable && config.nullableSortFieldPolicy == NullableSortFieldPolicy.ERROR) {
                throw InvalidSortException("Sorting by nullable field '${sort.field}' is not allowed by this configuration")
            } else {
                supported += sort
            }
        }

        return ScreenedSorts(supported = supported, ignored = ignored)
    }
}
