package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldValueMapper
import org.jetbrains.exposed.v1.core.Column

internal class ColumnBoundValueMapper<T : Comparable<T>>(
    val column: Column<T?>,
    val mapper: ColumnValueMapper<T>
) : SortFieldValueMapper<T> {

    override fun fromString(value: String?): T? = mapper.valueFromString(column, value)

    override fun toString(value: T?): String? = mapper.valueToString(column, value)
}