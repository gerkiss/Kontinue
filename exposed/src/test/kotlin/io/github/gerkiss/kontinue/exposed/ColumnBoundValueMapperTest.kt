package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.stubs.sortFieldValueMapperStub
import io.github.gerkiss.kontinue.exposed.stubs.cursorValueCodecStub
import org.jetbrains.exposed.v1.core.Table
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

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
            cursorValueCodecStub<Double> {
                onDecode = {
                    captured = it
                    99.0
                }
            }
        )

        val result = mapper.fromString("anything")

        assertEquals("anything", captured)
        assertEquals(99.0, result)
    }

    @Test
    fun `given value the codec rejects, when fromString is called, then InvalidCursorException is thrown`() {
        val mapper = ColumnBoundValueMapper(
            MapperTable.score,
            cursorValueCodecStub<Double> { onDecode = { error("parse error") } }
        )

        val exception = assertFailsWith<InvalidCursorException> {
            mapper.fromString("bad")
        }

        val message = exception.message.orEmpty()
        assertContains(message, "bad")
        assertContains(message, "mapper_table.score")
        assertContains(message, "parse error")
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
            cursorValueCodecStub<Double> {
                onEncode = {
                    captured = it
                    "42"
                }
            }
        )

        val result = mapper.toString(1.0)

        assertEquals(1.0, captured)
        assertEquals("42", result)
    }

    // endregion

    // region exposedColumnBoundValueMapper

    @Test
    fun `given ColumnBoundValueMapper, when exposedColumnBoundValueMapper is called, then same mapper is returned`() {
        val mapper = ColumnBoundValueMapper(MapperTable.score, cursorValueCodecStub<Double>())

        assertEquals(mapper, mapper.exposedColumnBoundValueMapper())
    }

    @Test
    fun `given a mapper of another port, when exposedColumnBoundValueMapper is called, then IllegalArgumentException is thrown`() {
        val foreign = sortFieldValueMapperStub<Double>()

        val exception = assertFailsWith<IllegalArgumentException> {
            foreign.exposedColumnBoundValueMapper()
        }

        assertContains(exception.message.orEmpty(), "SortFieldValueMapperStub")
    }

    // endregion
}
