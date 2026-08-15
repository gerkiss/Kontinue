package io.github.gerkiss.kontinue.ktor.stubs

import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.PageRequestNormalizer
import io.github.gerkiss.kontinue.core.RawPageRequest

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