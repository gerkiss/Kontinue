package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.helpers.assertName
import io.github.gerkiss.kontinue.core.helpers.assertReference
import io.github.gerkiss.kontinue.core.helpers.assertTable
import io.github.gerkiss.kontinue.exposed.helpers.TestIdTable
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.stubs.cursorValueCodecStub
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

    // region codec

    @Test
    fun `given no codec, when sortField is called, then the built-in one for the column type is used`() {
        val field = sortField(TestTable.id)

        val boundMapper = assertIs<ColumnBoundValueMapper<Int>>(field.valueMapper)
        assertEquals("42", boundMapper.codec.encode(42))
    }

    @Test
    fun `given a custom codec, when sortField is called, then that codec is used`() {
        val customCodec = cursorValueCodecStub<Int>()
        val field = sortField(TestTable.id, codec = customCodec)

        val boundMapper = assertIs<ColumnBoundValueMapper<Int>>(field.valueMapper)
        assertEquals(customCodec, boundMapper.codec)
    }

    // endregion
}