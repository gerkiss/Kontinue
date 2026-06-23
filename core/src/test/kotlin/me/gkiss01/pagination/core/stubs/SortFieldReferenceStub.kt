package me.gkiss01.pagination.core.stubs

import me.gkiss01.pagination.core.SortFieldReference

data class SortFieldReferenceStub<T : Comparable<T>>(
    override val isNullable: Boolean = false
) : SortFieldReference<T>