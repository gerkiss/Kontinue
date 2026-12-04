package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceStub
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private object ReferenceTable : Table("reference_table") {
    val id = integer("id")
    val score = double("score").nullable()
}

private object ReferenceIdTable : IntIdTable("reference_id_table")

class ColumnReferenceTest {

    // region isNullable

    @Test
    fun `given nullable column, when isNullable is accessed, then it returns true`() {
        val reference = ColumnReference.from(ReferenceTable.score)

        assertTrue(reference.isNullable)
    }

    @Test
    fun `given non-nullable column, when isNullable is accessed, then it returns false`() {
        val reference = ColumnReference.from(ReferenceTable.id)

        assertFalse(reference.isNullable)
    }

    @Test
    fun `given non-nullable column marked as nullable, when isNullable is accessed, then it returns true`() {
        val reference = ColumnReference.from(ReferenceTable.id).asNullable()

        assertTrue(reference.isNullable)
    }

    // endregion

    // region from

    @Test
    fun `given non-nullable column, when from is called, then column is stored as nullable type`() {
        val reference = ColumnReference.from(ReferenceTable.id)

        @Suppress("UNCHECKED_CAST")
        assertEquals(ReferenceTable.id as Column<Int?>, reference.column)
    }

    @Test
    fun `given nullable column, when from is called, then column is stored`() {
        val reference = ColumnReference.from(ReferenceTable.score)

        assertEquals(ReferenceTable.score, reference.column)
    }

    @Test
    fun `given EntityID column, when from is called, then unwrapped id column is stored`() {
        val reference = ColumnReference.from(ReferenceIdTable.id)

        @Suppress("UNCHECKED_CAST")
        assertEquals(ReferenceIdTable.id.unwrapEntityId() as Column<Int?>, reference.column)
    }

    // endregion

    // region exposedColumnReference

    @Test
    fun `given ColumnReference, when exposedColumnReference is called, then same reference is returned`() {
        val reference = ColumnReference.from(ReferenceTable.id)

        assertEquals(reference, reference.exposedColumnReference())
    }

    @Test
    fun `given non-ColumnReference reference, when exposedColumnReference is called, then IllegalArgumentException is thrown`() {
        val foreign = sortFieldReferenceStub<Int>()

        val exception = assertFailsWith<IllegalArgumentException> {
            foreign.exposedColumnReference()
        }

        assertContains(exception.message.orEmpty(), "SortFieldReferenceStub")
    }

    // endregion
}
