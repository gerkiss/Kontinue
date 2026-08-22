package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.helpers.assertName
import io.github.gerkiss.kontinue.core.helpers.assertReference
import io.github.gerkiss.kontinue.core.helpers.assertTable
import io.github.gerkiss.kontinue.exposed.helpers.TestIdTable
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.stubs.columnValueMapperStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ColumnSortFieldTest {

    // region reference

    @Test
    fun `given non-nullable column, when sortField is called, then reference points to the correct column`() {
        val field = sortField(TestTable.id)

        field.assertReference(ColumnReference.from(TestTable.id))
    }

    @Test
    fun `given nullable column, when sortField is called, then reference points to the correct column`() {
        val field = sortField(TestTable.score)

        field.assertReference(ColumnReference.from(TestTable.score))
    }

    @Test
    fun `given EntityID column, when sortField is called, then reference points to the unwrapped id column`() {
        val field = sortField(TestIdTable.id)

        field.assertReference(ColumnReference.from(TestIdTable.id))
    }

    // endregion

    // region derived name and table

    @Test
    fun `given non-nullable column, when sortField is called, then name and table are derived from column`() {
        val field = sortField(TestTable.id)

        field.assertName("id")
        field.assertTable("test_table")
    }

    @Test
    fun `given nullable column, when sortField is called, then name and table are derived from column`() {
        val field = sortField(TestTable.score)

        field.assertName("score")
        field.assertTable("test_table")
    }

    @Test
    fun `given EntityID column, when sortField is called, then name and table are derived from underlying id column`() {
        val field = sortField(TestIdTable.id)

        field.assertName("id")
        field.assertTable("test_id_table")
    }

    // endregion

    // region name override

    @Test
    fun `given non-nullable column with explicit name, when sortField is called, then the override is applied`() {
        val field = sortField(TestTable.id, name = "my_id")

        field.assertName("my_id")
        field.assertTable("test_table")
    }

    @Test
    fun `given nullable column with explicit name, when sortField is called, then the override is applied`() {
        val field = sortField(TestTable.score, name = "my_score")

        field.assertName("my_score")
        field.assertTable("test_table")
    }

    @Test
    fun `given EntityID column with explicit name, when sortField is called, then the override is applied`() {
        val field = sortField(TestIdTable.id, name = "pk")

        field.assertName("pk")
        field.assertTable("test_id_table")
    }

    // endregion

    // region value mapper

    @Test
    fun `given no value mapper, when sortField is called, then default mapper is used`() {
        val field = sortField(TestTable.id)

        val boundMapper = assertIs<ColumnBoundValueMapper<Int>>(field.valueMapper)
        assertIs<DefaultColumnValueMapper<Int>>(boundMapper.mapper)
    }

    @Test
    fun `given custom value mapper, when sortField is called, then that mapper is used`() {
        val customMapper = columnValueMapperStub<Int>()
        val field = sortField(TestTable.id, mapper = customMapper)

        val boundMapper = assertIs<ColumnBoundValueMapper<Int>>(field.valueMapper)
        assertIs<ColumnValueMapper<Int>>(boundMapper.mapper)
        assertEquals(customMapper, boundMapper.mapper)
    }

    // endregion
}