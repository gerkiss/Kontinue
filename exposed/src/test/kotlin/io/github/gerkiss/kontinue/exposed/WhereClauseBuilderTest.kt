package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.stubs.lexicographicPredicateBuilderStub
import io.github.gerkiss.kontinue.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class WhereClauseBuilderTest {

    private lateinit var capturedComponents: List<ComparableComponent>

    private fun builder(
        nullFlagSpecBuilder: NullFlagSpecBuilder = nullFlagSpecBuilderStub()
    ) = DefaultWhereClauseBuilder(
        predicateBuilder = lexicographicPredicateBuilderStub {
            onBuild = { capturedComponents = it; Op.TRUE }
        },
        nullFlagSpecBuilder = nullFlagSpecBuilder
    )

    private fun nullFlagSpecBuilder(spec: NullFlagSpec) =
        nullFlagSpecBuilderStub { onBuild = { _, _, _ -> spec } }

    private fun boundPlan(vararg fields: BoundSortField<*>) = BoundSortPlan(
        normalizedSorts = fields.map { it.sort },
        fields = fields.toList(),
        ignoredSorts = emptyList()
    )

    // region empty plan

    @Test
    fun `given no bound fields, when built, then empty component list is passed to predicate builder`() {
        builder().build(paginationConfig(), boundPlan())

        assertEquals(emptyList(), capturedComponents)
    }

    // endregion

    // region non-nullable column

    @Test
    fun `given non-nullable column with non-null pivot, when built, then single ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = false }
        val bound = BoundSortField(SortSpec("id", SortDirection.ASC, "42"), sortField(TestTable.id))

        builder().build(config, boundPlan(bound))

        assertEquals(1, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
    }

    @Test
    fun `given non-nullable column with null pivot, when built, then throws InvalidCursorException`() {
        val config = paginationConfig { nullSortEnabled = false }
        val bound = BoundSortField(SortSpec("id", SortDirection.ASC, null), sortField(TestTable.id))

        assertFailsWith<InvalidCursorException> {
            builder().build(config, boundPlan(bound))
        }
    }

    // endregion

    // region nullable column with nullSortEnabled = false

    @Test
    fun `given nullSortEnabled false and nullable column with non-null pivot, when built, then single ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = false }
        val bound = BoundSortField(SortSpec("score", SortDirection.ASC, "3.14"), sortField(TestTable.score))

        builder().build(config, boundPlan(bound))

        assertEquals(1, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
    }

    // endregion

    // region nullable column with nullSortEnabled = true

    @Test
    fun `given nullSortEnabled true and nullable column with non-null pivot, when built, then NullComponent followed by ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        val bound = BoundSortField(SortSpec("score", SortDirection.ASC, "3.14"), sortField(TestTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        assertEquals(2, capturedComponents.size)
        assertIs<NullComponent>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given nullSortEnabled true and nullable column with null pivot, when built, then only NullComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        val bound = BoundSortField(SortSpec("score", SortDirection.ASC, null), sortField(TestTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        assertEquals(1, capturedComponents.size)
        assertIs<NullComponent>(capturedComponents[0])
    }

    // endregion

    // region multiple sorts

    @Test
    fun `given two non-nullable sorts, when built, then two ValueComponents are passed in order`() {
        val config = paginationConfig { nullSortEnabled = false }
        val bound1 = BoundSortField(SortSpec("id", SortDirection.ASC, "1"), sortField(TestTable.id))
        val bound2 = BoundSortField(SortSpec("id", SortDirection.DESC, "2"), sortField(TestTable.id))

        builder().build(config, boundPlan(bound1, bound2))

        assertEquals(2, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given non-nullable then nullable sort with non-null pivot, when built, then ValueComponent then NullComponent+ValueComponent are passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        val bound1 = BoundSortField(SortSpec("id", SortDirection.ASC, "1"), sortField(TestTable.id))
        val bound2 = BoundSortField(SortSpec("score", SortDirection.ASC, "3.14"), sortField(TestTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound1, bound2))

        assertEquals(3, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<NullComponent>(capturedComponents[1])
        assertIs<ValueComponent<*>>(capturedComponents[2])
    }

    @Test
    fun `given non-nullable then nullable sort with null pivot, when built, then ValueComponent then only NullComponent are passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        val bound1 = BoundSortField(SortSpec("id", SortDirection.ASC, "1"), sortField(TestTable.id))
        val bound2 = BoundSortField(SortSpec("score", SortDirection.ASC, null), sortField(TestTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(1)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound1, bound2))

        assertEquals(2, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<NullComponent>(capturedComponents[1])
    }

    // endregion

    // region component contents

    @Test
    fun `given nullable column with non-null pivot, when built, then ValueComponent contains correct data`() {
        val config = paginationConfig { nullSortEnabled = true }
        val bound = BoundSortField(SortSpec("score", SortDirection.ASC, "3.14"), sortField(TestTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        val valueComponent = assertIs<ValueComponent<*>>(capturedComponents[1])
        assertEquals(bound, valueComponent.field)
    }

    @Test
    fun `given nullable column with null pivot, when built, then NullComponent contains correct data`() {
        val config = paginationConfig { nullSortEnabled = true }
        val bound = BoundSortField(SortSpec("score", SortDirection.ASC, null), sortField(TestTable.score))
        val nullFlagSpec = NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0))

        builder(nullFlagSpecBuilder(nullFlagSpec)).build(config, boundPlan(bound))

        val nullComponent = assertIs<NullComponent>(capturedComponents[0])
        assertEquals(nullFlagSpec, nullComponent.spec)
    }

    @Test
    fun `given nullable column, when built, then nullFlagSpecBuilder is called with the configured null sort order and the decoded pivot`() {
        val config = paginationConfig {
            nullSortEnabled = true
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        var capturedSortOrder: NullSortOrder? = null
        var capturedPivotValue: Any? = "NOT_SET"
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, sortOrder, pivotValue ->
                capturedSortOrder = sortOrder
                capturedPivotValue = pivotValue
                NullFlagSpec(intLiteral(0), SortDirection.DESC, intLiteral(1))
            }
        }
        val bound = BoundSortField(SortSpec("score", SortDirection.ASC, "1.0"), sortField(TestTable.score))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        assertEquals(NullSortOrder.NULLS_LAST, capturedSortOrder)
        assertEquals(1.0, capturedPivotValue)
    }

    // endregion
}
