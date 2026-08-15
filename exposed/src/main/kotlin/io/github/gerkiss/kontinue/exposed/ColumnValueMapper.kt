package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidCursorException
import org.jetbrains.exposed.v1.core.Column

public interface ColumnValueMapper<T> {
    public fun valueFromString(column: Column<T?>, value: String?): T?
    public fun valueToString(column: Column<T?>, value: T?): String?
}

internal class DefaultColumnValueMapper<T : Comparable<T>> : ColumnValueMapper<T> {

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