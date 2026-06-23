package me.gkiss01.pagination.core

public interface SortFieldReferenceResolver {
    public fun <T : Comparable<T>> resolve(reference: SortFieldReference<T>): T?
}