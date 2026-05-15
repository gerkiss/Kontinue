package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidCursorException
import me.gkiss01.pagination.exposed.helpers.ColumnTypeStub
import me.gkiss01.pagination.exposed.helpers.columnTypeStub
import me.gkiss01.pagination.exposed.helpers.stub
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ColumnValueMapperTest {

    private val mapper = defaultColumnValueMapper<Int>()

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

        val result = mapper.valueFromString(null, column)

        assertNull(result)
    }

    @Test
    fun `given non-null value, when valueFromString is called, then columnType valueFromDB is used`() {
        val stub = columnTypeStub { onValueFromDB = { 99 } }
        val column = columnWithStubType(stub)

        val result = mapper.valueFromString("anything", column)

        assertEquals(99, result)
    }

    @Test
    fun `given value that columnType rejects, when valueFromString is called, then InvalidCursorException is thrown`() {
        val stub = columnTypeStub<Int> { onValueFromDB = { error("parse error") } }
        val column = columnWithStubType(stub)

        assertFailsWith<InvalidCursorException> {
            mapper.valueFromString("bad", column)
        }
    }

    // endregion

    // region valueToString

    @Test
    fun `given null value, when valueToString is called, then null is returned without calling columnType`() {
        val stub = columnTypeStub<Int>()
        val column = columnWithStubType(stub)

        val result = mapper.valueToString(null, column)

        assertNull(result)
    }

    @Test
    fun `given non-null value, when valueToString is called, then columnType valueToDB is used and returned as string`() {
        val stub = columnTypeStub<Int> { onValueToDB = { 42 } }
        val column = columnWithStubType(stub)

        val result = mapper.valueToString(1, column)

        assertEquals("42", result)
    }

    // endregion
}