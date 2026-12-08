package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.ScreenedSorts
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.SortFieldScreener
import io.github.gerkiss.kontinue.core.SortSpec

fun sortFieldScreenerStub(
    block: SortFieldScreenerStub.() -> Unit = {}
): SortFieldScreenerStub = SortFieldScreenerStub().apply(block)

class SortFieldScreenerStub(
    var onScreen: (PaginationConfig, List<SortFieldRegistry>, List<SortSpec>) -> ScreenedSorts = { _, _, _ ->
        error("SortFieldScreenerStub.onScreen was not configured")
    }
) : SortFieldScreener {

    override fun screen(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): ScreenedSorts = onScreen(config, registries, sorts)
}
