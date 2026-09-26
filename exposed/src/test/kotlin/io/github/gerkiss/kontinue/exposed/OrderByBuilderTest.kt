package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.boundPlan
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.assertHasOnlyOrderBy
import io.github.gerkiss.kontinue.exposed.helpers.assertHasOnlyOrderByInOrder
import io.github.gerkiss.kontinue.exposed.helpers.assertOrderByCount
import io.github.gerkiss.kontinue.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private object OrderByTable : Table("order_by_table") {
    val id = integer("id")
    val name = varchar("name", 255)
    val score = double("score").nullable()
}

class OrderByBuilderTest {

    // region orderBy expressions

    @Test
    fun `given no bound fields, when built, then orderBy is empty`() {
        val builder = DefaultOrderByBuilder(nullFlagSpecBuilderStub())

        val result = builder.build(paginationConfig(), boundPlan())

        result.assertOrderByCount(0)
    }

    @Test
    fun `given non-nullable bound field, when built, then orderBy has one column entry`() {
        val sort = sort("id", SortDirection.DESC)
        val bound = BoundSortField(sort = sort, field = sortField(OrderByTable.id))
        val builder = DefaultOrderByBuilder(nullFlagSpecBuilderStub())

        val result = builder.build(paginationConfig(), boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.id, SortOrder.DESC))
    }

    @Test
    fun `given non-nullable bound field, when built, then nullFlagSpecBuilder is never called`() {
        val sort = sort("id", SortDirection.ASC)
        val bound = BoundSortField(sort = sort, field = sortField(OrderByTable.id))
        val builder = DefaultOrderByBuilder(
            nullFlagSpecBuilderStub {
                onBuild = { _, _, _ -> error("NullFlagSpecBuilder.build should not be called for non-nullable column") }
            }
        )

        val result = builder.build(paginationConfig(), boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.id, SortOrder.ASC))
    }

    @Test
    fun `given non-nullable and nullable bound fields, when built, then nullable field gets a null flag entry before its column entry`() {
        val nullFlagExpression = intLiteral(99)
        val builder = DefaultOrderByBuilder(
            nullFlagSpecBuilderStub {
                onBuild = { _, _, _ ->
                    NullFlagSpec(
                        expression = nullFlagExpression,
                        direction = SortDirection.ASC,
                        pivotExpression = intLiteral(0)
                    )
                }
            }
        )
        val boundName = BoundSortField(sort("name", SortDirection.DESC), sortField(OrderByTable.name))
        val boundScore = BoundSortField(sort("score", SortDirection.ASC), sortField(OrderByTable.score))
        val config = paginationConfig()

        val result = builder.build(config, boundPlan(boundName, boundScore))

        result.assertHasOnlyOrderByInOrder(
            OrderByEntry(OrderByTable.name, SortOrder.DESC),
            OrderByEntry(nullFlagExpression, SortOrder.ASC),
            OrderByEntry(OrderByTable.score, SortOrder.ASC)
        )
    }

    // endregion

    // region null flag arguments

    @Test
    fun `given nullable bound field, when built, then nullFlagSpecBuilder is called with the configured null sort order and a null pivot`() {
        var capturedSortOrder: NullSortOrder? = null
        var capturedPivotValue: Any? = "NOT_CAPTURED"
        val builder = DefaultOrderByBuilder(
            nullFlagSpecBuilderStub {
                onBuild = { _, sortOrder, pivotValue ->
                    capturedSortOrder = sortOrder
                    capturedPivotValue = pivotValue
                    NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0))
                }
            }
        )
        val bound = BoundSortField(sort("score", SortDirection.ASC, pivotValue = "3.14"), sortField(OrderByTable.score))
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_FIRST }

        builder.build(config, boundPlan(bound))

        assertEquals(NullSortOrder.NULLS_FIRST, capturedSortOrder)
        assertNull(capturedPivotValue, "ORDER BY places all null rows together, so it has no pivot")
    }

    // endregion
}
