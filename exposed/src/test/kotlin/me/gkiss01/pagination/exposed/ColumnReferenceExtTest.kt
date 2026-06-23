package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortFieldReference
import me.gkiss01.pagination.exposed.helpers.TestTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ColumnReferenceExtTest {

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