package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldReference
import io.github.gerkiss.kontinue.exposed.helpers.TestIdTable
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import org.jetbrains.exposed.v1.core.Column
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ColumnReferenceTest {

    // region from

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

    // endregion

    // region exposedColumnReference

    @Test
    fun `given ColumnReference, when exposedColumnReference is called, then same reference is returned`() {
        val reference = ColumnReference.from(TestTable.id)

        assertEquals(reference, reference.exposedColumnReference())
    }

    @Test
    fun `given non-ColumnReference reference, when exposedColumnReference is called, then throws`() {
        val foreign = object : SortFieldReference<Int> {
            override val isNullable = false
        }

        assertFailsWith<IllegalArgumentException> {
            foreign.exposedColumnReference()
        }
    }

    // endregion
}
