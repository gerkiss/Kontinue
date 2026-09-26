package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.helpers.assertName
import io.github.gerkiss.kontinue.core.helpers.assertReference
import io.github.gerkiss.kontinue.core.helpers.assertTable
import io.github.gerkiss.kontinue.exposed.stubs.cursorValueCodecStub
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

private object SortFieldTable : Table("sort_field_table") {
    val id = integer("id")
    val score = double("score").nullable()
}

private object SortFieldIdTable : IntIdTable("sort_field_id_table")

class ColumnSortFieldTest {

    // region reference

    @Test
    fun `given non-nullable column, when sortField is called, then reference points to the correct column`() {
        val field = sortField(SortFieldTable.id)

        field.assertReference(ColumnReference.from(SortFieldTable.id))
    }

    @Test
    fun `given nullable column, when sortField is called, then reference points to the correct column`() {
        val field = sortField(SortFieldTable.score)

        field.assertReference(ColumnReference.from(SortFieldTable.score))
    }

    @Test
    fun `given EntityID column, when sortField is called, then reference points to the unwrapped id column`() {
        val field = sortField(SortFieldIdTable.id)

        field.assertReference(ColumnReference.from(SortFieldIdTable.id))
    }

    // endregion

    // region derived name and table

    @Test
    fun `given non-nullable column, when sortField is called, then name and table are derived from column`() {
        val field = sortField(SortFieldTable.id)

        field.assertName("id")
        field.assertTable("sort_field_table")
    }

    @Test
    fun `given nullable column, when sortField is called, then name and table are derived from column`() {
        val field = sortField(SortFieldTable.score)

        field.assertName("score")
        field.assertTable("sort_field_table")
    }

    @Test
    fun `given EntityID column, when sortField is called, then name and table are derived from underlying id column`() {
        val field = sortField(SortFieldIdTable.id)

        field.assertName("id")
        field.assertTable("sort_field_id_table")
    }

    // endregion

    // region name override

    @Test
    fun `given non-nullable column with explicit name, when sortField is called, then the override is applied`() {
        val field = sortField(SortFieldTable.id, name = "my_id")

        field.assertName("my_id")
        field.assertTable("sort_field_table")
    }

    @Test
    fun `given nullable column with explicit name, when sortField is called, then the override is applied`() {
        val field = sortField(SortFieldTable.score, name = "my_score")

        field.assertName("my_score")
        field.assertTable("sort_field_table")
    }

    @Test
    fun `given EntityID column with explicit name, when sortField is called, then the override is applied`() {
        val field = sortField(SortFieldIdTable.id, name = "pk")

        field.assertName("pk")
        field.assertTable("sort_field_id_table")
    }

    // endregion

    // region codec

    @Test
    fun `given no codec, when sortField is called, then the built-in one for the column type is used`() {
        val field = sortField(SortFieldTable.id)

        val boundMapper = assertIs<ColumnBoundValueMapper<Int>>(field.valueMapper)
        assertEquals("42", boundMapper.codec.encode(42))
    }

    @Test
    fun `given a custom codec, when sortField is called, then that codec is used`() {
        val customCodec = cursorValueCodecStub<Int>()
        val field = sortField(SortFieldTable.id, codec = customCodec)

        val boundMapper = assertIs<ColumnBoundValueMapper<Int>>(field.valueMapper)
        assertEquals(customCodec, boundMapper.codec)
    }

    // endregion
}
