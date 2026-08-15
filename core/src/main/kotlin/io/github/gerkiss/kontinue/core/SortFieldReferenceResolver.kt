package io.github.gerkiss.kontinue.core

public interface SortFieldReferenceResolver {
    public fun <T : Comparable<T>> resolve(reference: SortFieldReference<T>): T?
}