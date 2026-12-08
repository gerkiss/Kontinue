package io.github.gerkiss.kontinue.core

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class PaginationConfigTest {

    // region default values

    @Test
    fun `given all default values, when config created, then no exception is thrown`() {
        PaginationConfig()
    }

    @Test
    fun `given no arguments, when config created, then every setting has its default value`() {
        val config = PaginationConfig()

        assertNull(config.defaultPageSize)
        assertEquals(100, config.maxPageSize)
        assertEquals(SortDirection.ASC, config.defaultSortDirection)
        assertEquals(NullableSortFieldPolicy.ALLOW, config.nullableSortFieldPolicy)
        assertEquals(NullSortOrder.NULLS_LAST, config.nullSortOrder)
        assertEquals(DuplicateSortPolicy.ERROR, config.duplicateSortPolicy)
        assertEquals(UnsupportedSortFieldPolicy.ERROR, config.unsupportedSortFieldPolicy)
        assertEquals(UnlimitedPageSizePolicy.ERROR, config.unlimitedPageSizePolicy)
        assertEquals(PredicateMode.NORMAL, config.predicateMode)
        assertEquals(1, config.cursorVersion)
    }

    // endregion

    // region maxPageSize

    @Test
    fun `given maxPageSize of zero, when config created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            PaginationConfig(maxPageSize = 0)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "maxPageSize")
        assertContains(message, "0")
    }

    @Test
    fun `given negative maxPageSize, when config created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            PaginationConfig(maxPageSize = -1)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "maxPageSize")
        assertContains(message, "-1")
    }

    @Test
    fun `given maxPageSize of Int MAX_VALUE, when config created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            PaginationConfig(maxPageSize = Int.MAX_VALUE)
        }

        assertContains(exception.message.orEmpty(), "maxPageSize")
    }

    @Test
    fun `given maxPageSize one below Int MAX_VALUE, when config created, then no exception is thrown`() {
        PaginationConfig(maxPageSize = Int.MAX_VALUE - 1)
    }

    // endregion

    // region defaultPageSize

    @Test
    fun `given defaultPageSize of zero, when config created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultPageSize = 0, maxPageSize = 100)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "defaultPageSize")
        assertContains(message, "0")
    }

    @Test
    fun `given negative defaultPageSize, when config created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultPageSize = -1, maxPageSize = 100)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "defaultPageSize")
        assertContains(message, "-1")
    }

    @Test
    fun `given defaultPageSize greater than maxPageSize, when config created, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            PaginationConfig(defaultPageSize = 200, maxPageSize = 100)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "defaultPageSize")
        assertContains(message, "maxPageSize")
        assertContains(message, "200")
        assertContains(message, "100")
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
