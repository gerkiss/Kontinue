package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldReference
import io.github.gerkiss.kontinue.core.SortFieldValueMapper
import io.github.gerkiss.kontinue.core.stubs.SortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldValueMapperStub

fun <T : Comparable<T>> sortField(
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
