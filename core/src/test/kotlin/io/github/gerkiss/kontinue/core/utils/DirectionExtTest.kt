package io.github.gerkiss.kontinue.core.utils

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.SortDirection
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DirectionExtTest {

    // region accepted spellings

    @Test
    fun `given lowercase direction text, when converted, then the matching direction is returned`() {
        assertEquals(SortDirection.ASC, "asc".toSortDirection())
        assertEquals(SortDirection.DESC, "desc".toSortDirection())
    }

    @Test
    fun `given uppercase direction text, when converted, then the matching direction is returned`() {
        assertEquals(SortDirection.ASC, "ASC".toSortDirection())
        assertEquals(SortDirection.DESC, "DESC".toSortDirection())
    }

    @Test
    fun `given mixed case direction text, when converted, then the matching direction is returned`() {
        assertEquals(SortDirection.ASC, "AsC".toSortDirection())
        assertEquals(SortDirection.DESC, "dEsC".toSortDirection())
    }

    // endregion

    // region rejected text

    @Test
    fun `given text that names no direction, when converted, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> { "up".toSortDirection() }

        val message = exception.message.orEmpty()
        assertContains(message, "up")
        assertContains(message, "asc")
        assertContains(message, "desc")
    }

    @Test
    fun `given empty text, when converted, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> { "".toSortDirection() }

        val message = exception.message.orEmpty()
        assertContains(message, "asc")
        assertContains(message, "desc")
    }

    // endregion
}
