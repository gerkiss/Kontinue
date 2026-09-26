package io.github.gerkiss.kontinue.exposed

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

private object ResolverTable : Table("resolver_table") {
    val id = integer("id")
    val name = varchar("name", 255)
    val score = double("score").nullable()
}

private object ResolverIdTable : IntIdTable("resolver_id_table")

class ResultRowReferenceResolverTest {

    // region resolve

    @Test
    fun `given int column, when resolved, then returns int value from row`() {
        val row = ResultRow.createAndFillValues(mapOf(ResolverTable.id to 42))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(ResolverTable.id))

        assertEquals(42, result)
    }

    @Test
    fun `given string column, when resolved, then returns string value from row`() {
        val row = ResultRow.createAndFillValues(mapOf(ResolverTable.name to "Alice"))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(ResolverTable.name))

        assertEquals("Alice", result)
    }

    @Test
    fun `given entity id column, when resolved, then returns unwrapped id value from row`() {
        val row = ResultRow.createAndFillValues(mapOf(ResolverIdTable.id to 7))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(ResolverIdTable.id))

        assertEquals(7, result)
    }

    @Test
    fun `given nullable column with null value, when resolved, then returns null`() {
        val row = ResultRow.createAndFillValues(mapOf(ResolverTable.score to null))
        val resolver = ResultRowReferenceResolver(row)

        val result = resolver.resolve(ColumnReference.from(ResolverTable.score))

        assertNull(result)
    }

    // endregion

}

