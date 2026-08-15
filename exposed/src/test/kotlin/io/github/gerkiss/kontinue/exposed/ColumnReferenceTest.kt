package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.exposed.helpers.TestIdTable
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import org.jetbrains.exposed.v1.core.Column
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ColumnReferenceTest {

    @Test
    fun `given nullable column, when isNullable is accessed, then it returns true`() {
        val reference = ColumnReference.from(TestTable.score)

        assertTrue(reference.isNullable)
    }

    @Test
    fun `given non-nullable column, when isNullable is accessed, then it returns false`() {
        val reference = ColumnReference.from(TestTable.id)

        assertFalse(reference.isNullable)
    }

    @Test
    fun `given non-nullable column, when from is called, then column is stored as nullable type`() {
        val reference = ColumnReference.from(TestTable.id)

        @Suppress("UNCHECKED_CAST")
        assertEquals(TestTable.id as Column<Int?>, reference.column)
    }

    @Test
    fun `given nullable column, when from is called, then column is stored`() {
        val reference = ColumnReference.from(TestTable.score)

        assertEquals(TestTable.score, reference.column)
    }

    @Test
    fun `given EntityID column, when from is called, then unwrapped id column is stored`() {
        val reference = ColumnReference.from(TestIdTable.id)

        @Suppress("UNCHECKED_CAST")
        assertEquals(TestIdTable.id.unwrapEntityId() as Column<Int?>, reference.column)
    }
}