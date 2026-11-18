package io.github.gerkiss.kontinue.core

/**
 * Binds a [SortPlan]'s sorts to the fields the query's registries expose.
 *
 * Every name is expected to resolve: the client's sorts have already been screened by
 * [SortFieldScreener], and a tie-breaker component is registered by construction. A name that does
 * not resolve is therefore a mistake in the caller's pipeline rather than in the request. It is
 * still reported as an [InvalidSortException] rather than dropped, so no page is served from part of
 * a plan.
 */
public interface SortPlanBinder {

    /**
     * The [sorts] with the field each one names.
     *
     * @param registries The query's registries, in the order a bare name is looked up in
     * @param sorts The plan's sorts, in plan order
     * @throws InvalidSortException if a name resolves to no field
     */
    public fun bind(
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): BoundSortPlan
}

/**
 * Resolves each sort against the registries in order, through [SortFieldRegistry.lookupField], and
 * binds it to the first field that answers. A name no registry knows is refused with an
 * [InvalidSortException].
 */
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
