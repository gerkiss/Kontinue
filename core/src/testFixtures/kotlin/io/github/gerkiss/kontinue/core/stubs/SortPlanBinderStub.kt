package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.SortPlanBinder
import io.github.gerkiss.kontinue.core.SortSpec

fun sortPlanBinderStub(
    block: SortPlanBinderStub.() -> Unit = {}
): SortPlanBinderStub = SortPlanBinderStub().apply(block)

class SortPlanBinderStub(
    var onBind: (List<SortFieldRegistry>, List<SortSpec>) -> BoundSortPlan = { _, _ ->
        error("SortPlanBinderStub.onBind was not configured")
    }
) : SortPlanBinder {

    override fun bind(
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): BoundSortPlan = onBind(registries, sorts)
}
