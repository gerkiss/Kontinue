package me.gkiss01.pagination.core

data class SortField<T : Comparable<T>>(
    val reference: SortFieldReference<T>,
    val valueMapper: SortFieldValueMapper<T>,
    val name: String,
    val table: String
) {
    val qualifiedName: String get() = "$table.$name"

    fun encodeValue(value: T?): String? = valueMapper.toString(value)
    fun decodeValue(value: String?): T? = valueMapper.fromString(value)
    fun resolveReference(referenceResolver: SortFieldReferenceResolver): String? =
        encodeValue(referenceResolver.resolve(reference))
}