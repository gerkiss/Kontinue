package me.gkiss01.pagination.core.stubs

import me.gkiss01.pagination.core.SortField
import me.gkiss01.pagination.core.SortFieldReference
import me.gkiss01.pagination.core.SortFieldValueMapper

fun <T : Comparable<T>> sortFieldStub(
    reference: SortFieldReference<T> = SortFieldReferenceStub(),
    valueMapper: SortFieldValueMapper<T> = sortFieldValueMapperStub(),
    name: String = "stub_field",
    table: String = "stub_table"
): SortField<T> = SortField(
    reference = reference,
    valueMapper = valueMapper,
    name = name,
    table = table
)