package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.exposed.helpers.TestIdTable
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import org.jetbrains.exposed.v1.core.ResultRow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResultRowReferenceResolverTest {

    @Test
    fun `given int column, when resolved, then returns int value from row`() {
        val row = ResultRow.createAndFillValues(mapOf(TestTable.id to 42))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(TestTable.id))

        assertEquals(42, result)
    }

    @Test
    fun `given string column, when resolved, then returns string value from row`() {
        val row = ResultRow.createAndFillValues(mapOf(TestTable.name to "Alice"))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(TestTable.name))

        assertEquals("Alice", result)
    }

    @Test
    fun `given entity id column, when resolved, then returns unwrapped id value from row`() {
        val row = ResultRow.createAndFillValues(mapOf(TestIdTable.id to 7))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(TestIdTable.id))

        assertEquals(7, result)
    }

    @Test
    fun `given nullable column with null value, when resolved, then returns null`() {
        val row = ResultRow.createAndFillValues(mapOf(TestTable.score to null))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(TestTable.score))

        assertNull(result)
    }
}

