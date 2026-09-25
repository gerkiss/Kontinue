package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertName
import io.github.gerkiss.kontinue.core.helpers.assertTable
import io.github.gerkiss.kontinue.core.stubs.SortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldStub
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class SortFieldRegistryTest {

    // region Construction

    @Test
    fun `given no fields, when registry is created, then IllegalArgumentException is thrown`() {
        assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry()
        }
    }

    @Test
    fun `given unique qualified names, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test_table"),
            sortFieldStub<Int>(name = "name", table = "test_table")
        )
    }

    @Test
    fun `given duplicate qualified names, when registry is created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry(
                sortFieldStub<Int>(name = "id", table = "test"),
                sortFieldStub<Int>(name = "id", table = "test")
            )
        }

        assertContains(exception.message.orEmpty(), "test.id")
    }

    @Test
    fun `given same simple name but different tables, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test"),
            sortFieldStub<Int>(name = "id", table = "another")
        )
    }

    // endregion

    // region Tie-breaker

    @Test
    fun `given no tie-breaker, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(fields = listOf(sortFieldStub<Int>(name = "id", table = "test_table")))
    }

    @Test
    fun `given tie-breaker referring to a field by simple name, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(
            fields = listOf(sortFieldStub<Int>(name = "id", table = "test_table")),
            tieBreaker = listOf(TieBreakerField("id"))
        )
    }

    @Test
    fun `given tie-breaker referring to a field by qualified name, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(
            fields = listOf(sortFieldStub<Int>(name = "id", table = "test_table")),
            tieBreaker = listOf(TieBreakerField("test_table.id"))
        )
    }

    @Test
    fun `given composite tie-breaker of distinct fields, when registry is created, then no exception is thrown`() {
        SortFieldRegistry(
            fields = listOf(
                sortFieldStub<Int>(name = "org_id", table = "test_table"),
                sortFieldStub<Int>(name = "user_id", table = "test_table")
            ),
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id"))
        )
    }

    @Test
    fun `given tie-breaker naming the same field twice, when registry is created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry(
                fields = listOf(sortFieldStub<Int>(name = "id", table = "test_table")),
                tieBreaker = listOf(TieBreakerField("id"), TieBreakerField("id"))
            )
        }

        assertContains(exception.message.orEmpty(), "test_table.id")
    }

    @Test
    fun `given tie-breaker naming the same field by simple and qualified name, when registry is created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry(
                fields = listOf(sortFieldStub<Int>(name = "id", table = "test_table")),
                tieBreaker = listOf(TieBreakerField("id"), TieBreakerField("test_table.id"))
            )
        }

        assertContains(exception.message.orEmpty(), "test_table.id")
    }

    @Test
    fun `given tie-breaker referring to an unregistered field, when registry is created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry(
                fields = listOf(sortFieldStub<Int>(name = "id", table = "test_table")),
                tieBreaker = listOf(TieBreakerField("nonexistent"))
            )
        }

        assertContains(exception.message.orEmpty(), "nonexistent")
    }

    /**
     * A tie-breaker makes the row order unique, which a nullable field cannot do: the rows holding
     * null in it are ordered by nothing that follows, so a page boundary can fall between two of
     * them and the next page starts from a position that does not identify a row.
     */
    @Test
    fun `given tie-breaker naming a nullable field, when registry is created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry(
                fields = listOf(
                    sortFieldStub<Int>(
                        reference = SortFieldReferenceStub(isNullable = true),
                        name = "archived_at",
                        table = "test_table"
                    )
                ),
                tieBreaker = listOf(TieBreakerField("archived_at"))
            )
        }

        assertContains(exception.message.orEmpty(), "test_table.archived_at")
    }

    @Test
    fun `given tie-breaker referring to a field of another table, when registry is created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            SortFieldRegistry(
                fields = listOf(sortFieldStub<Int>(name = "id", table = "test_table")),
                tieBreaker = listOf(TieBreakerField("another_table.id"))
            )
        }

        assertContains(exception.message.orEmpty(), "another_table.id")
    }

    // endregion

    // region Lookup

    @Test
    fun `given qualified name, when looked up, then exact field is returned`() {
        val registry = SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test_table"),
            sortFieldStub<Int>(name = "name", table = "test_table")
        )

        val result = registry.lookupField("test_table.name")

        assertNotNull(result)
        result.assertName("name")
        result.assertTable("test_table")
    }

    @Test
    fun `given simple name, when looked up, then exact field is returned`() {
        val registry = SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test_table"),
            sortFieldStub<Int>(name = "name", table = "test_table")
        )

        val result = registry.lookupField("name")

        assertNotNull(result)
        result.assertName("name")
        result.assertTable("test_table")
    }

    @Test
    fun `given ambiguous simple name, when looked up by simple name, then first matching field is returned`() {
        val registry = SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test"),
            sortFieldStub<Int>(name = "id", table = "another")
        )

        val result = registry.lookupField("id")

        assertNotNull(result)
        result.assertName("id")
        result.assertTable("test")
    }

    @Test
    fun `given ambiguous simple name, when looked up by qualified name, then correct table field is returned`() {
        val registry = SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test"),
            sortFieldStub<Int>(name = "id", table = "another")
        )

        val result = registry.lookupField("another.id")

        assertNotNull(result)
        result.assertName("id")
        result.assertTable("another")
    }

    @Test
    fun `given unknown name, when looked up, then null is returned`() {
        val registry = SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test_table")
        )

        assertNull(registry.lookupField("nonexistent"))
        assertNull(registry.lookupField("test_table.nonexistent"))
    }

    // endregion

}