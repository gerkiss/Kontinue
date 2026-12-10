package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.SortFieldReference

fun <T : Comparable<T>> sortFieldReferenceStub(
    isNullable: Boolean = false
): SortFieldReferenceStub<T> = SortFieldReferenceStub(isNullable)

data class SortFieldReferenceStub<T : Comparable<T>>(
    override val isNullable: Boolean = false
) : SortFieldReference<T> {

    override fun asNullable(): SortFieldReferenceStub<T> = copy(isNullable = true)
}
