package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidCursorException
import me.gkiss01.pagination.core.NullSortOrder
import me.gkiss01.pagination.core.SortDirection
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.core.helpers.paginationConfig
import me.gkiss01.pagination.exposed.helpers.*
import me.gkiss01.pagination.exposed.stubs.columnValueMapperStub
import me.gkiss01.pagination.exposed.stubs.lexicographicPredicateBuilderStub
import me.gkiss01.pagination.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class WhereClauseSpecBuilderTest {

    private fun builder(
        lexicographicPredicateBuilder: LexicographicPredicateBuilder = lexicographicPredicateBuilderStub()
    ) = DefaultWhereClauseSpecBuilder(lexicographicPredicateBuilder)

    @Suppress("UNCHECKED_CAST")
    private fun <T : Comparable<T>> resolvedSort(
        sort: SortSpec,
        column: Column<T?>,
        mappedPivot: T? = null
    ): ResolvedSortSpec<T> {
        val columnValueMapper = columnValueMapperStub { onValueFromString = { _, _ -> mappedPivot } }
        return ResolvedSortSpec(sort = sort, column = column, mapper = columnValueMapper)
    }

    private fun orderBySpec(
        vararg resolvedSorts: ResolvedSortSpec<*>,
        nullFlagSpecBuilder: NullFlagSpecBuilder = nullFlagSpecBuilderStub()
    ) = OrderBySpec(
        normalizedSorts = resolvedSorts.map { it.sort },
        appliedSorts = resolvedSorts.map { it.sort },
        ignoredSorts = emptyList(),
        orderBy = emptyList(),
        resolvedSorts = resolvedSorts.toList(),
        nullFlagSpecBuilder = nullFlagSpecBuilder
    )

    // region empty resolvedSorts

    @Test
    fun `given no resolved sorts, when built, then empty component list is passed to predicate builder`() {
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }

        builder(lexicographicPredicateBuilder).build(paginationConfig(), orderBySpec())

        assertEquals(emptyList(), capturedComponents)
    }

    // endregion

    // region non-nullable column

    @Test
    fun `given non-nullable column with non-null pivot, when built, then single ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = false }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val sort = resolvedSort(SortSpec("id", SortDirection.ASC, "42"), TestTable.id.asComparableColumn(), mappedPivot = 42)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort))

        assertEquals(1, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
    }

    @Test
    fun `given non-nullable column with null pivot, when built, then throws InvalidCursorException`() {
        val config = paginationConfig { nullSortEnabled = false }
        val sort = resolvedSort(SortSpec("id", SortDirection.ASC, null), TestTable.id.asComparableColumn(), mappedPivot = null)

        assertFailsWith<InvalidCursorException> {
            builder().build(config, orderBySpec(sort))
        }
    }

    // endregion

    // region nullable column with nullSortEnabled = false

    @Test
    fun `given nullSortEnabled false and nullable column with non-null pivot, when built, then single ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = false }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val sort = resolvedSort(SortSpec("score", SortDirection.ASC, "3.14"), TestTable.score, mappedPivot = 3.14)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort))

        assertEquals(1, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
    }

    // endregion

    // region nullable column with nullSortEnabled = true

    @Test
    fun `given nullSortEnabled true and nullable column with non-null pivot, when built, then NullFlagComponent followed by ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val sort = resolvedSort(SortSpec("score", SortDirection.ASC, "3.14"), TestTable.score, mappedPivot = 3.14)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort, nullFlagSpecBuilder = nullFlagSpecBuilder))

        assertEquals(2, capturedComponents.size)
        assertIs<NullFlagComponent>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given nullSortEnabled true and nullable column with null pivot, when built, then only NullFlagComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val sort = resolvedSort(SortSpec("score", SortDirection.ASC, null), TestTable.score, mappedPivot = null)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort, nullFlagSpecBuilder = nullFlagSpecBuilder))

        assertEquals(1, capturedComponents.size)
        assertIs<NullFlagComponent>(capturedComponents[0])
    }

    // endregion

    // region multiple sorts

    @Test
    fun `given two non-nullable sorts, when built, then two ValueComponents are passed in order`() {
        val config = paginationConfig { nullSortEnabled = false }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val sort1 = resolvedSort(SortSpec("id", SortDirection.ASC, "1"), TestTable.id.asComparableColumn(), mappedPivot = 1)
        val sort2 = resolvedSort(SortSpec("id", SortDirection.DESC, "2"), TestTable.id.asComparableColumn(), mappedPivot = 2)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort1, sort2))

        assertEquals(2, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given non-nullable then nullable sort with non-null pivot, when built, then ValueComponent then NullFlagComponent+ValueComponent are passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val sort1 = resolvedSort(SortSpec("id", SortDirection.ASC, "1"), TestTable.id.asComparableColumn(), mappedPivot = 1)
        val sort2 = resolvedSort(SortSpec("score", SortDirection.ASC, "3.14"), TestTable.score, mappedPivot = 3.14)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort1, sort2, nullFlagSpecBuilder = nullFlagSpecBuilder))

        assertEquals(3, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<NullFlagComponent>(capturedComponents[1])
        assertIs<ValueComponent<*>>(capturedComponents[2])
    }

    @Test
    fun `given non-nullable then nullable sort with null pivot, when built, then ValueComponent then only NullFlagComponent are passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(1)) }
        }
        val sort1 = resolvedSort(SortSpec("id", SortDirection.ASC, "1"), TestTable.id.asComparableColumn(), mappedPivot = 1)
        val sort2 = resolvedSort(SortSpec("score", SortDirection.ASC, null), TestTable.score, mappedPivot = null)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort1, sort2, nullFlagSpecBuilder = nullFlagSpecBuilder))

        assertEquals(2, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<NullFlagComponent>(capturedComponents[1])
    }

    // endregion

    // region component contents

    @Test
    fun `given nullable column with non-null pivot, when built, then ValueComponent contains correct column and pivot`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val sort = resolvedSort(SortSpec("score", SortDirection.ASC, "3.14"), TestTable.score, mappedPivot = 3.14)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort, nullFlagSpecBuilder = nullFlagSpecBuilder))

        assertIs<ValueComponent<*>>(capturedComponents[1])
        val valueComponent = capturedComponents[1] as ValueComponent<*>
        assertEquals(TestTable.score, valueComponent.column)
        assertEquals(3.14, valueComponent.pivotValue)
    }

    @Test
    fun `given nullable column with null pivot, when built, then NullFlagComponent contains spec returned by nullFlagSpecBuilder`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val expectedExpression = intLiteral(1)
        val expectedPivotExpression = intLiteral(0)
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(expectedExpression, SortDirection.ASC, expectedPivotExpression) }
        }
        val sort = resolvedSort(SortSpec("score", SortDirection.ASC, null), TestTable.score, mappedPivot = null)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort, nullFlagSpecBuilder = nullFlagSpecBuilder))

        assertIs<NullFlagComponent>(capturedComponents[0])
        val nullFlagComponent = capturedComponents[0] as NullFlagComponent
        assertEquals(expectedExpression, nullFlagComponent.expression)
        assertEquals(SortDirection.ASC, nullFlagComponent.direction)
        assertEquals(expectedPivotExpression, nullFlagComponent.pivotExpression)
    }

    @Test
    fun `given nullable column, when built, then nullFlagSpecBuilder is called with correct arguments`() {
        val config = paginationConfig {
            nullSortEnabled = true
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val lexicographicPredicateBuilder = lexicographicPredicateBuilderStub { onBuild = { Op.TRUE } }
        var capturedSortOrder: NullSortOrder? = null
        var capturedPivotValue: Any? = "NOT_SET"
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, sortOrder, pivotValue ->
                capturedSortOrder = sortOrder
                capturedPivotValue = pivotValue
                NullFlagSpec(intLiteral(0), SortDirection.DESC, intLiteral(1))
            }
        }
        val sort = resolvedSort(SortSpec("score", SortDirection.ASC, "1.0"), TestTable.score, mappedPivot = 1.0)

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(sort, nullFlagSpecBuilder = nullFlagSpecBuilder))

        assertEquals(NullSortOrder.NULLS_LAST, capturedSortOrder)
        assertEquals(1.0, capturedPivotValue)
    }

    // endregion
}