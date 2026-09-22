package io.github.gerkiss.kontinue.core

import kotlin.test.Test
import kotlin.test.assertFailsWith

class PageRequestTest {

    // region pageSize

    @Test
    fun `given a negative page size, when created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PageRequest(pageSize = -1, sorts = emptyList(), cursor = null)
        }
    }

    @Test
    fun `given a page size of Int MAX_VALUE, when created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PageRequest(pageSize = Int.MAX_VALUE, sorts = emptyList(), cursor = null)
        }
    }

    @Test
    fun `given a page size of zero, when created, then no exception is thrown`() {
        PageRequest(pageSize = 0, sorts = emptyList(), cursor = null)
    }

    @Test
    fun `given a page size one below Int MAX_VALUE, when created, then no exception is thrown`() {
        PageRequest(pageSize = Int.MAX_VALUE - 1, sorts = emptyList(), cursor = null)
    }

    // endregion
}
