package io.github.gerkiss.kontinue.exposed.stubs

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ColumnType
import org.jetbrains.exposed.v1.core.Table

internal fun <T : Any> columnTypeStub(
    block: ColumnTypeStub<T>.() -> Unit = {}
): ColumnTypeStub<T> = ColumnTypeStub<T>().apply(block)

internal class ColumnTypeStub<T : Any>(
    var onValueFromDB: (Any) -> T = { _ ->
        error("ColumnTypeStub.onValueFromDB was not configured")
    },
    var onValueToDB: (T) -> Any? = { _ ->
        error("ColumnTypeStub.onValueToDB was not configured")
    }
) : ColumnType<T>() {

    override fun sqlType(): String = "STUB"

    override fun valueFromDB(value: Any): T = onValueFromDB(value)

    override fun valueToDB(value: T?): Any? = if (value == null) null else onValueToDB(value)
}

internal fun <T : Any> Table.stub(name: String, stub: ColumnTypeStub<T>): Column<T> =
    registerColumn(name, stub)
