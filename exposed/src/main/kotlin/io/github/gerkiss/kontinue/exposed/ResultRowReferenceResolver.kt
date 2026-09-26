package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldReference
import io.github.gerkiss.kontinue.core.SortFieldReferenceResolver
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
