package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.core.helpers.assertBoundSortField
import io.github.gerkiss.kontinue.core.helpers.boundPlan
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.assertNullFlagSpec
import io.github.gerkiss.kontinue.exposed.stubs.lexicographicPredicateBuilderStub
import io.github.gerkiss.kontinue.exposed.stubs.nullFlagSpecBuilderStub
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.intLiteral

private object WhereClauseTable : Table("where_clause_table") {
    val id = integer("id")
    val score = double("score").nullable()
}

class WhereClauseBuilderTest {

    private lateinit var capturedComponents: List<ExposedComponent>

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
        val config = paginationConfig()
        val bound = BoundSortField(sort("id", pivotValue = "42"), sortField(WhereClauseTable.id))

        builder().build(config, boundPlan(bound))

        assertEquals(1, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
    }

    @Test
    fun `given non-nullable column with null pivot, when built, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val bound = BoundSortField(sort("id", pivotValue = null), sortField(WhereClauseTable.id))

        val exception = assertFailsWith<InvalidCursorException> {
            builder().build(config, boundPlan(bound))
        }

        assertContains(exception.message.orEmpty(), "where_clause_table.id")
    }

    // endregion

    // region nullable column

    @Test
    fun `given nullable column with non-null pivot, when built, then NullComponent followed by ValueComponent is passed`() {
        val config = paginationConfig()
        val bound = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        assertEquals(2, capturedComponents.size)
        assertIs<NullComponent>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given nullable column with null pivot, when built, then only NullComponent is passed`() {
        val config = paginationConfig()
        val bound = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        assertEquals(1, capturedComponents.size)
        assertIs<NullComponent>(capturedComponents[0])
    }

    // endregion

    // region multiple sorts

    @Test
    fun `given two non-nullable sorts, when built, then two ValueComponents are passed in order`() {
        val config = paginationConfig()
        val bound1 = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "2"), sortField(WhereClauseTable.id))

        builder().build(config, boundPlan(bound1, bound2))

        assertEquals(2, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given non-nullable then nullable sort with non-null pivot, when built, then ValueComponent then NullComponent+ValueComponent are passed`() {
        val config = paginationConfig()
        val bound1 = BoundSortField(sort("id", pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound1, bound2))

        assertEquals(3, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<NullComponent>(capturedComponents[1])
        assertIs<ValueComponent<*>>(capturedComponents[2])
    }

    @Test
    fun `given non-nullable then nullable sort with null pivot, when built, then ValueComponent then only NullComponent are passed`() {
        val config = paginationConfig()
        val bound1 = BoundSortField(sort("id", pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))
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
        val config = paginationConfig()
        val bound = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        val valueComponent = assertIs<ValueComponent<*>>(capturedComponents[1])
        assertBoundSortField(bound, valueComponent.field)
    }

    @Test
    fun `given nullable column with null pivot, when built, then NullComponent contains correct data`() {
        val config = paginationConfig()
        val bound = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))
        val nullFlagSpec = NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0))

        builder(nullFlagSpecBuilder(nullFlagSpec)).build(config, boundPlan(bound))

        val nullComponent = assertIs<NullComponent>(capturedComponents[0])
        assertNullFlagSpec(nullFlagSpec, nullComponent.spec)
    }

    @Test
    fun `given nullable column, when built, then nullFlagSpecBuilder is called with the configured null sort order and the decoded pivot`() {
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }
        var capturedSortOrder: NullSortOrder? = null
        var capturedPivotValue: Any? = "NOT_SET"
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, sortOrder, pivotValue ->
                capturedSortOrder = sortOrder
                capturedPivotValue = pivotValue
                NullFlagSpec(intLiteral(0), SortDirection.DESC, intLiteral(1))
            }
        }
        val bound = BoundSortField(sort("score", SortDirection.ASC, pivotValue = "1.0"), sortField(WhereClauseTable.score))

        builder(nullFlagSpecBuilder).build(config, boundPlan(bound))

        assertEquals(NullSortOrder.NULLS_LAST, capturedSortOrder)
        assertEquals(1.0, capturedPivotValue)
    }

    // endregion
}
