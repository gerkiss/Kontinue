package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortDirection
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.exposed.helpers.TestTable
import me.gkiss01.pagination.exposed.helpers.columnValueMapperStub
import org.jetbrains.exposed.v1.core.Column
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ResolvedSortSpecTest {

    private fun <T : Comparable<T>> resolvedSort(
        sort: SortSpec,
        column: Column<T?>,
        mappedPivot: T? = null
    ): ResolvedSortSpec<T> {
        val mapper = columnValueMapperStub { onValueFromString = { _, _ -> mappedPivot } }
        return ResolvedSortSpec(sort = sort, column = column, mapper = mapper)
    }

    @Test
    fun `field returns sort field name`() {
        val sort = SortSpec(field = "score", direction = SortDirection.ASC)
        val resolved = resolvedSort(sort, TestTable.score)

        assertEquals("score", resolved.field)
    }

    @Test
    fun `direction returns sort field direction`() {
        val sort = SortSpec(field = "score", direction = SortDirection.DESC)
        val resolved = resolvedSort(sort, TestTable.score)

        assertEquals(SortDirection.DESC, resolved.direction)
    }

    @Test
    fun `isNullable returns true for nullable column`() {
        val sort = SortSpec(field = "score", direction = SortDirection.ASC)
        val resolved = resolvedSort(sort, TestTable.score)

        assertEquals(true, resolved.isNullable)
    }

    @Test
    fun `isNullable returns false for non-nullable column`() {
        val sort = SortSpec(field = "id", direction = SortDirection.ASC)
        val resolved = resolvedSort(sort, TestTable.id.asComparableColumn())

        assertEquals(false, resolved.isNullable)
    }

    @Test
    fun `pivotValue returns mapped value from mapper`() {
        val sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = "3.14")
        val resolved = resolvedSort(sort, TestTable.score, mappedPivot = 3.14)

        assertEquals(3.14, resolved.pivotValue)
    }

    @Test
    fun `pivotValue returns null when mapper returns null`() {
        val sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = null)
        val resolved = resolvedSort(sort, TestTable.score, mappedPivot = null)

        assertNull(resolved.pivotValue)
    }
}