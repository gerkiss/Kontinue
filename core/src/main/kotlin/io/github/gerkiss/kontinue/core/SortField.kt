package io.github.gerkiss.kontinue.core

public data class SortField<T : Comparable<T>>(
    val reference: SortFieldReference<T>,
    val valueMapper: SortFieldValueMapper<T>,
    val name: String,
    val table: String
) {
    val qualifiedName: String get() = "$table.$name"

    public fun encodeValue(value: T?): String? = valueMapper.toString(value)
    public fun decodeValue(value: String?): T? = valueMapper.fromString(value)
    public fun resolveReference(referenceResolver: SortFieldReferenceResolver): String? =
        encodeValue(referenceResolver.resolve(reference))
}