package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.SortFieldReference
import io.github.gerkiss.kontinue.core.SortFieldReferenceResolver

fun sortFieldReferenceResolverStub(
    block: SortFieldReferenceResolverStub.() -> Unit = {}
): SortFieldReferenceResolverStub = SortFieldReferenceResolverStub().apply(block)

class SortFieldReferenceResolverStub(
    var onResolve: (SortFieldReference<*>) -> Any? = { _ ->
        error("SortFieldReferenceResolverStub.onResolve was not configured")
    }
) : SortFieldReferenceResolver {

    @Suppress("UNCHECKED_CAST")
    override fun <T : Comparable<T>> resolve(reference: SortFieldReference<T>): T? =
        onResolve(reference) as T?
}
