package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.core.stubs.sortFieldStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoundSortFieldTest {

    // region pivotValue

    @Test
    fun `given sort with non-null pivot value, when pivotValue is accessed, then decoded value is returned`() {
        val bound = BoundSortField(
            sort = sort(field = "score", direction = SortDirection.ASC, pivotValue = "3.14"),
            field = sortFieldStub(valueMapper = toStringValueMapper { it.toDouble() })
        )

        assertEquals(3.14, bound.pivotValue)
    }

    @Test
    fun `given sort with null pivot value, when pivotValue is accessed, then null is returned`() {
        val bound = BoundSortField(
            sort = sort(field = "score", direction = SortDirection.ASC, pivotValue = null),
            field = sortFieldStub(valueMapper = toStringValueMapper { it.toDouble() })
        )

        assertNull(bound.pivotValue)
    }

    // endregion
}
