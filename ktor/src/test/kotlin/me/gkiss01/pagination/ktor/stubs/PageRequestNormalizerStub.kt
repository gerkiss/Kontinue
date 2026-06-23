package me.gkiss01.pagination.ktor.stubs

import me.gkiss01.pagination.core.PageRequest
import me.gkiss01.pagination.core.PageRequestNormalizer
import me.gkiss01.pagination.core.RawPageRequest

fun pageRequestNormalizerStub(
    block: PageRequestNormalizerStub.() -> Unit = {}
): PageRequestNormalizerStub = PageRequestNormalizerStub().apply(block)

class PageRequestNormalizerStub(
    var onNormalize: (RawPageRequest) -> PageRequest = { _ ->
        error("PageRequestNormalizerStub.onNormalize was not configured")
    }
) : PageRequestNormalizer {

    override fun normalize(request: RawPageRequest): PageRequest =
        onNormalize(request)
}