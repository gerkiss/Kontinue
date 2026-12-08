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
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import kotlin.test.Test

private object OrderByTable : Table("order_by_table") {
    val id = integer("id")
    val name = varchar("name", 255)
    val score = double("score").nullable()
}

class OrderByBuilderTest {

    private val builder = DefaultOrderByBuilder()

    // region empty plan

    @Test
    fun `given no bound fields, when built, then orderBy is empty`() {
        val result = builder.build(paginationConfig(), boundPlan())

        result.assertOrderByCount(0)
    }

    // endregion

    // region non-nullable field

    @Test
    fun `given non-nullable bound field ascending, when built, then orderBy has its column ascending only`() {
        val bound = BoundSortField(
            sort = sort("id", SortDirection.ASC),
            field = sortField(OrderByTable.id)
        )

        val result = builder.build(paginationConfig(), boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.id, SortOrder.ASC))
    }

    @Test
    fun `given non-nullable bound field descending, when built, then orderBy has its column descending only`() {
        val bound = BoundSortField(
            sort = sort("id", SortDirection.DESC),
            field = sortField(OrderByTable.id)
        )

        val result = builder.build(paginationConfig(), boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.id, SortOrder.DESC))
    }

    // endregion

    // region nullable field

    @Test
    fun `given nullable bound field ascending and NULLS_LAST, when built, then orderBy places its nulls last`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = sortField(OrderByTable.score)
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val result = builder.build(config, boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.score, SortOrder.ASC_NULLS_LAST))
    }

    @Test
    fun `given nullable bound field ascending and NULLS_FIRST, when built, then orderBy places its nulls first`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = sortField(OrderByTable.score)
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_FIRST }

        val result = builder.build(config, boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.score, SortOrder.ASC_NULLS_FIRST))
    }

    @Test
    fun `given nullable bound field descending and NULLS_LAST, when built, then orderBy places its nulls last`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = sortField(OrderByTable.score)
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val result = builder.build(config, boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.score, SortOrder.DESC_NULLS_LAST))
    }

    @Test
    fun `given nullable bound field descending and NULLS_FIRST, when built, then orderBy places its nulls first`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = sortField(OrderByTable.score)
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_FIRST }

        val result = builder.build(config, boundPlan(bound))

        result.assertHasOnlyOrderBy(OrderByEntry(OrderByTable.score, SortOrder.DESC_NULLS_FIRST))
    }

    // endregion

    // region multiple fields

    @Test
    fun `given non-nullable and nullable bound fields, when built, then each gets one entry in plan order`() {
        val boundName = BoundSortField(
            sort = sort("name", SortDirection.DESC),
            field = sortField(OrderByTable.name)
        )
        val boundScore = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = sortField(OrderByTable.score)
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val result = builder.build(config, boundPlan(boundName, boundScore))

        result.assertHasOnlyOrderByInOrder(
            OrderByEntry(OrderByTable.name, SortOrder.DESC),
            OrderByEntry(OrderByTable.score, SortOrder.ASC_NULLS_LAST)
        )
    }

    // endregion
}
