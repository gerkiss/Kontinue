package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.exposed.helpers.*
import me.gkiss01.pagination.exposed.stubs.columnValueMapperStub
import kotlin.test.Test

class SortFieldTest {

    @Test
    fun `given non-nullable column, when sortField is called, then name and table are derived from column`() {
        val field = sortField(TestTable.id)

        field.assertName("id")
        field.assertTable("test_table")
        field.assertColumn(TestTable.id)
    }

    @Test
    fun `given non-nullable column with explicit name and table, when sortField is called, then overrides are applied`() {
        val field = sortField(TestTable.id, name = "my_id", table = "my_table")

        field.assertName("my_id")
        field.assertTable("my_table")
        field.assertColumn(TestTable.id)
    }

    @Test
    fun `given nullable column, when sortField is called, then name and table are derived from column`() {
        val field = sortField(TestTable.score)

        field.assertName("score")
        field.assertTable("test_table")
        field.assertColumn(TestTable.score)
    }

    @Test
    fun `given nullable column with explicit name and table, when sortField is called, then overrides are applied`() {
        val field = sortField(TestTable.score, name = "my_score", table = "my_table")

        field.assertName("my_score")
        field.assertTable("my_table")
        field.assertColumn(TestTable.score)
    }

    @Test
    fun `given EntityID column, when sortField is called, then name and table are derived from underlying id column`() {
        val field = sortField(TestIdTable.id)

        field.assertName("id")
        field.assertTable("test_id_table")
        field.assertColumn(TestIdTable.id)
    }

    @Test
    fun `given EntityID column with explicit name and table, when sortField is called, then overrides are applied`() {
        val field = sortField(TestIdTable.id, name = "pk", table = "override")

        field.assertName("pk")
        field.assertTable("override")
        field.assertColumn(TestIdTable.id)
    }

    @Test
    fun `given no mapper, when sortField is called, then default mapper is used`() {
        val field = sortField(TestTable.id)

        field.assertMapperIsDefault()
    }

    @Test
    fun `given custom mapper, when sortField is called, then that mapper is used`() {
        val customMapper = columnValueMapperStub<Int>()
        val field = sortField(TestTable.id, mapper = customMapper)

        field.assertMapper(customMapper)
    }

    @Test
    fun `given name and table, when qualifiedName is accessed, then it is tableName dot fieldName`() {
        val field = sortField(TestTable.name, name = "title", table = "books")

        field.assertQualifiedName("books.title")
    }
}