package io.github.gerkiss.kontinue.core

/**
 * Binds a [SortPlan]'s sorts to the fields the query's registries expose.
 *
 * Every name is expected to resolve: the client's sorts have already been screened by
 * [SortFieldScreener], and a tie-breaker component is registered by construction. A name that does
 * not resolve is therefore a mistake in the caller's pipeline rather than in the request, and is
 * reported as such rather than dropped.
 */
public interface SortPlanBinder {
    public fun bind(
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): BoundSortPlan
}

/** Resolves each sort against the registries in order, taking the first that knows the name. */
public object DefaultSortPlanBinder : SortPlanBinder {

    override fun bind(
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): BoundSortPlan {
        val fields = sorts.map { sort ->
            val field = registries.firstNotNullOfOrNull { it.lookupField(sort.field) }
                ?: throw InvalidSortException(
                    "Sort field '${sort.field}' is not registered by any of this query's tables."
                )

            BoundSortField(sort = sort, field = field)
        }

        return BoundSortPlan(fields = fields)
    }
}
