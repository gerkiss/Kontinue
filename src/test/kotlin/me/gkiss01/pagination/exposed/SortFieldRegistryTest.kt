package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.exposed.helpers.AnotherTestTable
import me.gkiss01.pagination.exposed.helpers.TestTable
import me.gkiss01.pagination.exposed.helpers.assertName
import me.gkiss01.pagination.exposed.helpers.assertTable
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SortFieldRegistryTest {

    // region Construction

    @Test
    fun `given no fields, when registry is created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry()
        }
    }

    @Test
    fun `given unique qualified names, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(
            sortField(TestTable.id),
            sortField(TestTable.name)
        )
    }

    @Test
    fun `given duplicate qualified names, when registry is created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry(
                sortField(TestTable.id, name = "id", table = "test"),
                sortField(TestTable.id, name = "id", table = "test")
            )
        }
    }

    @Test
    fun `given same simple name but different tables, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(
            sortField(TestTable.id, name = "id", table = "test"),
            sortField(AnotherTestTable.id, name = "id", table = "another")
        )
    }

    // endregion

    // region Lookup

    @Test
    fun `given qualified name, when looked up, then exact field is returned`() {
        val registry = SortFieldRegistry(
            sortField(TestTable.id),
            sortField(TestTable.name)
        )

        val result = registry.lookupField("test_table.name")

        assertNotNull(result)
        result.assertName("name")
        result.assertTable("test_table")
    }

    @Test
    fun `given simple name, when looked up, then exact field is returned`() {
        val registry = SortFieldRegistry(
            sortField(TestTable.id),
            sortField(TestTable.name)
        )

        val result = registry.lookupField("name")

        assertNotNull(result)
        result.assertName("name")
        result.assertTable("test_table")
    }

    @Test
    fun `given ambiguous simple name, when looked up by simple name, then first matching field is returned`() {
        val registry = SortFieldRegistry(
            sortField(TestTable.id, name = "id", table = "test"),
            sortField(AnotherTestTable.id, name = "id", table = "another")
        )

        val result = registry.lookupField("id")

        assertNotNull(result)
        result.assertName("id")
        result.assertTable("test")
    }

    @Test
    fun `given ambiguous simple name, when looked up by qualified name, then correct table field is returned`() {
        val registry = SortFieldRegistry(
            sortField(TestTable.id, name = "id", table = "test"),
            sortField(AnotherTestTable.id, name = "id", table = "another")
        )

        val result = registry.lookupField("another.id")

        assertNotNull(result)
        result.assertName("id")
        result.assertTable("another")
    }

    @Test
    fun `given unknown name, when looked up, then null is returned`() {
        val registry = SortFieldRegistry(
            sortField(TestTable.id)
        )

        assertNull(registry.lookupField("nonexistent"))
        assertNull(registry.lookupField("test_table.nonexistent"))
    }

    // endregion
}

