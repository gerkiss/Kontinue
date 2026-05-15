package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortCursorAnchor
import me.gkiss01.pagination.core.SortDirection
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.exposed.helpers.TestTable
import me.gkiss01.pagination.exposed.helpers.columnValueMapperStub
import me.gkiss01.pagination.exposed.helpers.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ResultRow
import kotlin.test.Test
import kotlin.test.assertEquals

class SortCursorBuilderTest {

    private val builder = DefaultSortCursorBuilder()

    private fun <T : Comparable<T>> resolvedSort(
        sort: SortSpec,
        column: Column<T?>,
        encodedValue: String?
    ): ResolvedSortSpec<T> {
        val columnValueMapper = columnValueMapperStub<T> { onValueToString = { _, _ -> encodedValue } }
        return ResolvedSortSpec(sort = sort, column = column, mapper = columnValueMapper)
    }

    private fun orderBySpec(
        normalizedSorts: List<SortSpec>,
        vararg resolvedSorts: ResolvedSortSpec<*>
    ) = OrderBySpec(
        normalizedSorts = normalizedSorts,
        appliedSorts = resolvedSorts.map { it.sort },
        ignoredSorts = normalizedSorts.filter { n -> resolvedSorts.none { it.field == n.field } },
        orderBy = emptyList(),
        resolvedSorts = resolvedSorts.toList(),
        nullFlagSpecBuilder = nullFlagSpecBuilderStub()
    )

    @Test
    fun `given no normalized sorts, when built, then cursor has empty anchors`() {
        val orderBy = orderBySpec(emptyList())
        val row = ResultRow.createAndFillValues(emptyMap())

        val cursor = builder.build(orderBy, row)

        assertEquals(emptyList(), cursor.anchors)
    }

    @Test
    fun `given any sorts, when built, then cursor has default version`() {
        val sort = SortSpec("id", SortDirection.ASC, "50")
        val resolved = resolvedSort(sort, TestTable.id.asComparableColumn(), encodedValue = "1")
        val orderBy = orderBySpec(listOf(sort), resolved)
        val row = ResultRow.createAndFillValues(mapOf(TestTable.id to 1))

        val cursor = builder.build(orderBy, row)

        assertEquals(1, cursor.version)
    }

    @Test
    fun `given resolved sort with non-null encoded value, when built, then cursor has anchor with correct field, direction and encoded value`() {
        val sort = SortSpec("id", SortDirection.ASC, "50")
        val resolved = resolvedSort(sort, TestTable.id.asComparableColumn(), encodedValue = "1")
        val orderBy = orderBySpec(listOf(sort), resolved)
        val row = ResultRow.createAndFillValues(mapOf(TestTable.id to 1))

        val cursor = builder.build(orderBy, row)

        val expected = SortCursorAnchor(field = "id", direction = SortDirection.ASC, value = "1")
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given resolved sort with null encoded value, when built, then anchor value is null`() {
        val sort = SortSpec("score", SortDirection.DESC, "99")
        val resolved = resolvedSort(sort, TestTable.score, encodedValue = null)
        val orderBy = orderBySpec(listOf(sort), resolved)
        val row = ResultRow.createAndFillValues(mapOf(TestTable.score to null))

        val cursor = builder.build(orderBy, row)

        val expected = SortCursorAnchor(field = "score", direction = SortDirection.DESC, value = null)
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given ignored sort (not in resolvedSorts), when built, then anchor value is null`() {
        val ignoredSort = SortSpec("unknown", SortDirection.ASC, "99")
        val orderBy = orderBySpec(listOf(ignoredSort))
        val row = ResultRow.createAndFillValues(emptyMap())

        val cursor = builder.build(orderBy, row)

        val expected = SortCursorAnchor(field = "unknown", direction = SortDirection.ASC, value = null)
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given two resolved sorts, when built, then cursor has two anchors in order`() {
        val sort1 = SortSpec("id", SortDirection.ASC, "50")
        val sort2 = SortSpec("name", SortDirection.DESC, "test")
        val resolved1 = resolvedSort(sort1, TestTable.id.asComparableColumn(), encodedValue = "1")
        val resolved2 = resolvedSort(sort2, TestTable.name.asComparableColumn(), encodedValue = "foo")
        val orderBy = orderBySpec(listOf(sort1, sort2), resolved1, resolved2)
        val row = ResultRow.createAndFillValues(mapOf(TestTable.id to 1, TestTable.name to "foo"))

        val cursor = builder.build(orderBy, row)

        val expectedFirst = SortCursorAnchor(field = "id", direction = SortDirection.ASC, value = "1")
        val expectedSecond = SortCursorAnchor(field = "name", direction = SortDirection.DESC, value = "foo")
        assertEquals(2, cursor.anchors.size)
        assertEquals(expectedFirst, cursor.anchors[0])
        assertEquals(expectedSecond, cursor.anchors[1])
    }
}