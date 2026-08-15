package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.exposed.stubs.ColumnTypeStub
import io.github.gerkiss.kontinue.exposed.stubs.columnTypeStub
import io.github.gerkiss.kontinue.exposed.stubs.stub
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ColumnValueMapperTest {

    private val mapper = DefaultColumnValueMapper<Int>()

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> columnWithStubType(stub: ColumnTypeStub<T>): Column<T?> {
        val table = object : Table("column_type_stub_table") {}
        return table.stub("stub", stub) as Column<T?>
    }

    // region valueFromString

    @Test
    fun `given null value, when valueFromString is called, then null is returned without calling columnType`() {
        val stub = columnTypeStub<Int>()
        val column = columnWithStubType(stub)

        val result = mapper.valueFromString(column, null)

        assertNull(result)
    }

    @Test
    fun `given non-null value, when valueFromString is called, then columnType valueFromDB is used`() {
        val stub = columnTypeStub { onValueFromDB = { 99 } }
        val column = columnWithStubType(stub)

        val result = mapper.valueFromString(column, "anything")

        assertEquals(99, result)
    }

    @Test
    fun `given value that columnType rejects, when valueFromString is called, then InvalidCursorException is thrown`() {
        val stub = columnTypeStub<Int> { onValueFromDB = { error("parse error") } }
        val column = columnWithStubType(stub)

        assertFailsWith<InvalidCursorException> {
            mapper.valueFromString(column, "bad")
        }
    }

    // endregion

    // region valueToString

    @Test
    fun `given null value, when valueToString is called, then null is returned without calling columnType`() {
        val stub = columnTypeStub<Int>()
        val column = columnWithStubType(stub)

        val result = mapper.valueToString(column, null)

        assertNull(result)
    }

    @Test
    fun `given non-null value, when valueToString is called, then columnType valueToDB is used and returned as string`() {
        val stub = columnTypeStub<Int> { onValueToDB = { 42 } }
        val column = columnWithStubType(stub)

        val result = mapper.valueToString(column, 1)

        assertEquals("42", result)
    }

    // endregion
}