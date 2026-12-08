package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldReference
import io.github.gerkiss.kontinue.core.stubs.sortCursorValueCodecStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceStub

fun <T : Comparable<T>> sortField(
    reference: SortFieldReference<T> = sortFieldReferenceStub(),
    valueCodec: SortCursorValueCodec<T> = sortCursorValueCodecStub(),
    name: String = "stub_field",
    table: String = "stub_table"
): SortField<T> = SortField(
    reference = reference,
    valueCodec = valueCodec,
    name = name,
    table = table
)
