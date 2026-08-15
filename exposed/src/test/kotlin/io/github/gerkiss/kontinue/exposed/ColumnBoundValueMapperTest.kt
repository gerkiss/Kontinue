package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.stubs.columnValueMapperStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColumnBoundValueMapperTest {

    // region fromString

    @Test
    fun `given non-null value, when fromString is called, then delegates to mapper with column and value`() {
        var capturedValue: String? = "NOT_SET"
        val mapper = columnValueMapperStub {
            onValueFromString = { _, value -> capturedValue = value; 3.14 }
        }
        val boundMapper = ColumnBoundValueMapper(TestTable.score, mapper)

        val result = boundMapper.fromString("3.14")

        assertEquals("3.14", capturedValue)
        assertEquals(3.14, result)
    }

    @Test
    fun `given null value, when fromString is called, then delegates to mapper with null`() {
        var capturedValue: String? = "NOT_SET"
        val mapper = columnValueMapperStub<Double> {
            onValueFromString = { _, value -> capturedValue = value; null }
        }
        val boundMapper = ColumnBoundValueMapper(TestTable.score, mapper)

        val result = boundMapper.fromString(null)

        assertNull(capturedValue)
        assertNull(result)
    }

    @Test
    fun `when fromString is called, then the correct column is passed to the mapper`() {
        var capturedColumn = TestTable.rating
        val mapper = columnValueMapperStub {
            onValueFromString = { col, _ -> capturedColumn = col; null }
        }
        val boundMapper = ColumnBoundValueMapper(TestTable.score, mapper)

        boundMapper.fromString("1.0")

        assertEquals(TestTable.score, capturedColumn)
    }

    // endregion

    // region toString

    @Test
    fun `given non-null value, when toString is called, then delegates to mapper with column and value`() {
        var capturedValue: Double? = null
        val mapper = columnValueMapperStub<Double> {
            onValueToString = { _, value -> capturedValue = value; "3.14" }
        }
        val boundMapper = ColumnBoundValueMapper(TestTable.score, mapper)

        val result = boundMapper.toString(3.14)

        assertEquals(3.14, capturedValue)
        assertEquals("3.14", result)
    }

    @Test
    fun `given null value, when toString is called, then delegates to mapper with null`() {
        var capturedValue: Double? = 999.0
        val mapper = columnValueMapperStub<Double> {
            onValueToString = { _, value -> capturedValue = value; null }
        }
        val boundMapper = ColumnBoundValueMapper(TestTable.score, mapper)

        val result = boundMapper.toString(null)

        assertNull(capturedValue)
        assertNull(result)
    }

    @Test
    fun `when toString is called, then the correct column is passed to the mapper`() {
        var capturedColumn = TestTable.rating
        val mapper = columnValueMapperStub {
            onValueToString = { col, _ -> capturedColumn = col; null }
        }
        val boundMapper = ColumnBoundValueMapper(TestTable.score, mapper)

        boundMapper.toString(1.0)

        assertEquals(TestTable.score, capturedColumn)
    }

    // endregion
}