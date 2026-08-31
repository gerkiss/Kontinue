package io.github.gerkiss.kontinue.core

/**
 * Binds a [SortPlan]'s sorts to the fields the query's registries expose.
 *
 * A framework integration calls this after building the plan and before translating the result
 * into its own ORDER BY and WHERE clauses.
 */
public interface SortPlanBinder {
    public fun bind(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): BoundSortPlan
}

public object DefaultSortPlanBinder : SortPlanBinder {

    override fun bind(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): BoundSortPlan {
        val fields = mutableListOf<BoundSortField<*>>()
        val ignoredSorts = mutableListOf<SortSpec>()

        for (sortSpec in normalizedSorts) {
            val sortField = registries.firstNotNullOfOrNull { it.lookupField(sortSpec.field) }

            if (sortField == null) {
                when (config.unsupportedSortFieldPolicy) {
                    UnsupportedSortFieldPolicy.ERROR ->
                        throw InvalidSortException("Unsupported sort field: '${sortSpec.field}'")

                    UnsupportedSortFieldPolicy.IGNORE ->
                        ignoredSorts += sortSpec
                }
            } else if (sortField.reference.isNullable && !config.nullSortEnabled) {
                throw InvalidSortException("Sorting by nullable field '${sortSpec.field}' is disabled by configuration")
            } else {
                fields += BoundSortField(sort = sortSpec, field = sortField)
            }
        }

        return BoundSortPlan(
            normalizedSorts = normalizedSorts,
            fields = fields,
            ignoredSorts = ignoredSorts
        )
    }
}
