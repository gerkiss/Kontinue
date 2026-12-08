package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.SortParser
import io.github.gerkiss.kontinue.core.SortSpec

fun sortParserStub(
    block: SortParserStub.() -> Unit = {}
): SortParserStub = SortParserStub().apply(block)

class SortParserStub(
    var onParse: (PaginationConfig, List<String>) -> List<SortSpec> = { _, _ ->
        error("SortParserStub.onParse was not configured")
    }
) : SortParser {

    override fun parse(config: PaginationConfig, rawSorts: List<String>): List<SortSpec> =
        onParse(config, rawSorts)
}
