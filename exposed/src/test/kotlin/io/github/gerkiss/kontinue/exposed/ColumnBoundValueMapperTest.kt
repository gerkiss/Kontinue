package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.exposed.stubs.cursorValueCodecStub
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.jetbrains.exposed.v1.core.Table

private object MapperTable : Table("mapper_table") {
    val score = double("score").nullable()
}

class ColumnBoundValueMapperTest {

    // region fromString

    @Test
    fun `given null value, when fromString is called, then null is returned without calling the codec`() {
        val mapper = ColumnBoundValueMapper(MapperTable.score, cursorValueCodecStub<Double>())

        assertNull(mapper.fromString(null))
    }

    @Test
    fun `given non-null value, when fromString is called, then the codec decodes it`() {
        var captured: String? = null
        val mapper = ColumnBoundValueMapper(
            MapperTable.score,
            cursorValueCodecStub<Double> { onDecode = { captured = it; 99.0 } }
        )

        val result = mapper.fromString("anything")

        assertEquals("anything", captured)
        assertEquals(99.0, result)
    }

    @Test
    fun `given value the codec rejects, when fromString is called, then InvalidCursorException names the column`() {
        val mapper = ColumnBoundValueMapper(
            MapperTable.score,
            cursorValueCodecStub<Double> { onDecode = { error("parse error") } }
        )

        val failure = assertFailsWith<InvalidCursorException> {
            mapper.fromString("bad")
        }

        assertContains(failure.message.orEmpty(), "bad")
        assertContains(failure.message.orEmpty(), "mapper_table.score")
        assertContains(failure.message.orEmpty(), "parse error")
    }

    // endregion

    // region toString

    @Test
    fun `given null value, when toString is called, then null is returned without calling the codec`() {
        val mapper = ColumnBoundValueMapper(MapperTable.score, cursorValueCodecStub<Double>())

        assertNull(mapper.toString(null))
    }

    @Test
    fun `given non-null value, when toString is called, then the codec encodes it`() {
        var captured: Double? = null
        val mapper = ColumnBoundValueMapper(
            MapperTable.score,
            cursorValueCodecStub<Double> { onEncode = { captured = it; "42" } }
        )

        val result = mapper.toString(1.0)

        assertEquals(1.0, captured)
        assertEquals("42", result)
    }

    // endregion
}
