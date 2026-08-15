package io.github.gerkiss.kontinue.core

import kotlin.test.Test
import kotlin.test.assertFailsWith

class PaginationConfigTest {

    // region default values

    @Test
    fun `given all default values, when config created, then no exception is thrown`() {
        PaginationConfig()
    }

    // endregion

    // region maxPageSize

    @Test
    fun `given maxPageSize of zero, when config created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PaginationConfig(maxPageSize = 0)
        }
    }

    @Test
    fun `given negative maxPageSize, when config created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PaginationConfig(maxPageSize = -1)
        }
    }

    // endregion

    // region defaultTieBreakerField

    @Test
    fun `given blank defaultTieBreakerField, when config created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultTieBreakerField = "   ")
        }
    }

    @Test
    fun `given empty defaultTieBreakerField, when config created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultTieBreakerField = "")
        }
    }

    // endregion

    // region defaultPageSize

    @Test
    fun `given defaultPageSize of zero, when config created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultPageSize = 0, maxPageSize = 100)
        }
    }

    @Test
    fun `given negative defaultPageSize, when config created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultPageSize = -1, maxPageSize = 100)
        }
    }

    @Test
    fun `given defaultPageSize greater than maxPageSize, when config created, then throws`() {
        assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultPageSize = 200, maxPageSize = 100)
        }
    }

    @Test
    fun `given defaultPageSize equal to maxPageSize, when config created, then no exception is thrown`() {
        PaginationConfig(defaultPageSize = 100, maxPageSize = 100)
    }

    @Test
    fun `given defaultPageSize less than maxPageSize, when config created, then no exception is thrown`() {
        PaginationConfig(defaultPageSize = 50, maxPageSize = 100)
    }

    // endregion
}