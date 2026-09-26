package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.SortFieldReference

data class SortFieldReferenceStub<T : Comparable<T>>(
    override val isNullable: Boolean = false
) : SortFieldReference<T>
