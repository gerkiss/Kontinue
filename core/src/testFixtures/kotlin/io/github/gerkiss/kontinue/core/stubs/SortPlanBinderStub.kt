package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.*

fun sortPlanBinderStub(
    block: SortPlanBinderStub.() -> Unit = {}
): SortPlanBinderStub = SortPlanBinderStub().apply(block)

class SortPlanBinderStub(
    var onBind: (PaginationConfig, List<SortFieldRegistry>, List<SortSpec>) -> BoundSortPlan = { _, _, _ ->
        error("SortPlanBinderStub.onBind was not configured")
    }
) : SortPlanBinder {

    override fun bind(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): BoundSortPlan = onBind(config, registries, normalizedSorts)
}
