package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidCursorException
import org.jetbrains.exposed.v1.core.Column

interface ColumnValueMapper<T> {
    fun valueFromString(value: String?, column: Column<T?>): T?
    fun valueToString(value: T?, column: Column<T?>): String?
}

@Suppress("UNCHECKED_CAST")
internal fun <T : Comparable<T>> defaultColumnValueMapper(): ColumnValueMapper<T> =
    DefaultColumnValueMapper as ColumnValueMapper<T>

private object DefaultColumnValueMapper : ColumnValueMapper<Any> {

    override fun valueFromString(value: String?, column: Column<Any?>): Any? {
        if (value == null) return null

        return try {
            column.columnType.valueFromDB(value)
        } catch (e: Exception) {
            throw InvalidCursorException("Cursor value '$value' cannot be coerced using ${column.columnType::class.simpleName}: ${e.message}")
        }
    }

    override fun valueToString(value: Any?, column: Column<Any?>): String? {
        if (value == null) return null
        return column.columnType.valueToDB(value).toString()
    }
}