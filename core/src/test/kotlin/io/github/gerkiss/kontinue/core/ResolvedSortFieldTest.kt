package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.stubs.sortFieldStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResolvedSortFieldTest {

    // region pivotValue

    @Test
    fun `given sort with non-null pivot value, when pivotValue is accessed, then decoded value is returned`() {
        val resolved = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = "3.14"),
            field = sortFieldStub(valueMapper = toStringValueMapper { it.toDouble() })
        )

        assertEquals(3.14, resolved.pivotValue)
    }

    @Test
    fun `given sort with null pivot value, when pivotValue is accessed, then null is returned`() {
        val resolved = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = null),
            field = sortFieldStub(valueMapper = toStringValueMapper { it.toDouble() })
        )

        assertNull(resolved.pivotValue)
    }

    // endregion

}