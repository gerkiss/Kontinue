package me.gkiss01.pagination.core.stubs

import me.gkiss01.pagination.core.SortFieldReference
import me.gkiss01.pagination.core.SortFieldReferenceResolver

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