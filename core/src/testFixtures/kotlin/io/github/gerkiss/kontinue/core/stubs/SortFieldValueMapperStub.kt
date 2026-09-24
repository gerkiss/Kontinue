package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.SortFieldValueMapper

fun <T : Comparable<T>> sortFieldValueMapperStub(
    block: SortFieldValueMapperStub<T>.() -> Unit = {}
): SortFieldValueMapperStub<T> = SortFieldValueMapperStub<T>().apply(block)

class SortFieldValueMapperStub<T : Comparable<T>>(
    var onFromString: (String?) -> T? = { _ ->
        error("SortFieldValueMapperStub.onFromString was not configured")
    },
    var onToString: (T?) -> String? = { _ ->
        error("SortFieldValueMapperStub.onToString was not configured")
    }
) : SortFieldValueMapper<T> {
    override fun fromString(value: String?): T? = onFromString(value)
    override fun toString(value: T?): String? = onToString(value)
}

fun <T : Comparable<T>> toStringValueMapper(
    fromString: (String) -> T,
    toString: (T?) -> String?
) = sortFieldValueMapperStub {
    onFromString = { value -> value?.let(fromString) }
    onToString = toString
}

fun <T : Comparable<T>> toStringValueMapper(
    fromString: (String) -> T
) = toStringValueMapper(fromString, toString = { it?.toString() })
