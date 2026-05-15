package me.gkiss01.pagination.exposed.helpers

import me.gkiss01.pagination.exposed.ColumnValueMapper
import org.jetbrains.exposed.v1.core.Column

fun <T : Comparable<T>> columnValueMapperStub(
    block: ColumnValueMapperStub<T>.() -> Unit = {}
): ColumnValueMapperStub<T> = ColumnValueMapperStub<T>().apply(block)

class ColumnValueMapperStub<T : Comparable<T>>(
    var onValueFromString: (String?, Column<T?>) -> T? = { _, _ ->
        error("ColumnValueMapperStub.onValueFromString was not configured")
    },
    var onValueToString: (T?, Column<T?>) -> String? = { _, _ ->
        error("ColumnValueMapperStub.onValueToString was not configured")
    }
) : ColumnValueMapper<T> {

    override fun valueFromString(value: String?, column: Column<T?>): T? =
        onValueFromString(value, column)

    override fun valueToString(value: T?, column: Column<T?>): String? =
        onValueToString(value, column)
}

