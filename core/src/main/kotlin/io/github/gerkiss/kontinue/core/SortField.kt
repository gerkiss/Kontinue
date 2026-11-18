package io.github.gerkiss.kontinue.core

/**
 * A field clients may sort by, with everything paging on it needs: how to read its value out of a
 * result row, and how to carry that value in a cursor.
 *
 * This is the unit a framework integration produces. [reference] and [valueMapper] are the two
 * framework-specific halves — the integration's own handle on the underlying value, and the
 * translation between that value and cursor text — while [name] and [table] are what a client writes
 * and what [SortFieldRegistry] resolves a request against.
 *
 * A framework integration is expected to build these from its own typed references rather than have
 * callers spell out columns as strings, see the `sortFieldRegistry` builder in the Exposed module.
 *
 * @param reference The integration's handle on the underlying value, opaque to core apart from
 * [SortFieldReference.isNullable]
 * @param valueMapper Encodes this field's values into cursor text and reads them back
 * @param name The name a client sorts by, which need not be the underlying column's
 * @param table The table, or the alias, this field belongs to. It is what tells two sides of a
 * self-join apart, and what [qualifiedName] is built from.
 */
public data class SortField<T : Comparable<T>>(
    val reference: SortFieldReference<T>,
    val valueMapper: SortFieldValueMapper<T>,
    val name: String,
    val table: String
) {
    /** The "table.name" form, which is how a field is named once a request has resolved to it. */
    val qualifiedName: String get() = "$table.$name"

    /** Returns [value] as the text a cursor carries. */
    public fun encodeValue(value: T?): String? = valueMapper.toString(value)

    /** Reads [value], as cursor text, back into this field's own type. */
    public fun decodeValue(value: String?): T? = valueMapper.fromString(value)

    /** Returns this field's value in the row [referenceResolver] represents, ready to anchor a cursor. */
    public fun resolveReference(referenceResolver: SortFieldReferenceResolver): String? =
        encodeValue(referenceResolver.resolve(reference))
}
