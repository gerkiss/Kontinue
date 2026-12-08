package io.github.gerkiss.kontinue.core

import kotlin.test.Test
import kotlin.test.assertIs
import kotlin.test.assertIsNot

class PaginationExceptionTest {

    // region hierarchy

    @Test
    fun `given the request failures, when their types are checked, then each is a pagination exception`() {
        assertIs<PaginationException>(InvalidPageSizeException("bad page size"))
        assertIs<PaginationException>(InvalidSortException("bad sort"))
        assertIs<PaginationException>(InvalidCursorException("bad cursor"))
    }

    @Test
    fun `given a pagination exception, when its type is checked, then it is unchecked`() {
        assertIs<RuntimeException>(PaginationException("bad request"))
    }

    /**
     * A declaration failure raises an [IllegalArgumentException], so a caller catching that to
     * report a broken setup must not also catch the failures a client caused.
     */
    @Test
    fun `given a pagination exception, when its type is checked, then it is not an illegal argument`() {
        assertIsNot<IllegalArgumentException>(PaginationException("bad request"))
    }

    // endregion
}
