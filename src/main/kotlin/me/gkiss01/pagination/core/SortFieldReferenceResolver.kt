package me.gkiss01.pagination.core

interface SortFieldReferenceResolver {
    fun <T : Comparable<T>> resolve(reference: SortFieldReference<T>): T?
}