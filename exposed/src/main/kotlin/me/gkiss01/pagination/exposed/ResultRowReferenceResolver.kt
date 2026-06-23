package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortFieldReference
import me.gkiss01.pagination.core.SortFieldReferenceResolver
import org.jetbrains.exposed.v1.core.ResultRow

internal class ResultRowReferenceResolver(
    private val row: ResultRow
) : SortFieldReferenceResolver {

    override fun <T : Comparable<T>> resolve(
        reference: SortFieldReference<T>
    ): T? {
        val exposedReference = reference.exposedColumnReference()
        return row.getOrNull(exposedReference.column)
    }
}