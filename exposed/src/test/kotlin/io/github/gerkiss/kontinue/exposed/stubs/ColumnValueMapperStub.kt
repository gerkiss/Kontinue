package io.github.gerkiss.kontinue.exposed.stubs

import io.github.gerkiss.kontinue.exposed.ColumnValueMapper
import org.jetbrains.exposed.v1.core.Column

fun <T : Comparable<T>> columnValueMapperStub(
    block: ColumnValueMapperStub<T>.() -> Unit = {}
): ColumnValueMapperStub<T> = ColumnValueMapperStub<T>().apply(block)

class ColumnValueMapperStub<T : Comparable<T>>(
    var onValueFromString: (Column<T?>, String?) -> T? = { _, _ ->
        error("ColumnValueMapperStub.onValueFromString was not configured")
    },
    var onValueToString: (Column<T?>, T?) -> String? = { _, _ ->
        error("ColumnValueMapperStub.onValueToString was not configured")
    }
) : ColumnValueMapper<T> {

    override fun valueFromString(column: Column<T?>, value: String?): T? =
        onValueFromString(column, value)

    override fun valueToString(column: Column<T?>, value: T?): String? =
        onValueToString(column, value)
}