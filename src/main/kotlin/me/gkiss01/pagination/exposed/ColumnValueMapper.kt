package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidCursorException
import org.jetbrains.exposed.v1.core.Column

interface ColumnValueMapper<T> {
    fun valueFromString(column: Column<T?>, value: String?): T?
    fun valueToString(column: Column<T?>, value: T?): String?
}

class DefaultColumnValueMapper<T : Comparable<T>> : ColumnValueMapper<T> {

    override fun valueFromString(column: Column<T?>, value: String?): T? {
        return value?.let {
            try {
                column.columnType.valueFromDB(it)
            } catch (e: Exception) {
                throw InvalidCursorException(
                    "Cursor value '$value' cannot be coerced using ${column.columnType::class.simpleName}: ${e.message}"
                )
            }
        }
    }

    override fun valueToString(column: Column<T?>, value: T?): String? {
        return column.columnType.valueToDB(value)?.toString()
    }
}