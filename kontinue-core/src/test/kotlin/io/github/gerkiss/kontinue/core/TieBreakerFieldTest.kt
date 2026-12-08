package io.github.gerkiss.kontinue.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class TieBreakerFieldTest {

    // region construction

    @Test
    fun `given a field name, when created, then the name is kept`() {
        val field = TieBreakerField("id")

        assertEquals("id", field.name)
    }

    @Test
    fun `given a qualified field name, when created, then the name is kept`() {
        val field = TieBreakerField("books.id")

        assertEquals("books.id", field.name)
    }

    @Test
    fun `given an empty name, when created, then IllegalArgumentException is thrown`() {
        assertFailsWith<IllegalArgumentException> {
            TieBreakerField("")
        }
    }

    @Test
    fun `given a blank name, when created, then IllegalArgumentException is thrown`() {
        assertFailsWith<IllegalArgumentException> {
            TieBreakerField("   ")
        }
    }

    // endregion

    // region direction

    @Test
    fun `given no direction, when created, then direction is null so the configured default applies`() {
        val field = TieBreakerField("id")

        assertNull(field.direction)
    }

    @Test
    fun `given an explicit direction, when created, then that direction is kept`() {
        val field = TieBreakerField("id", SortDirection.DESC)

        assertEquals(SortDirection.DESC, field.direction)
    }

    // endregion
}
