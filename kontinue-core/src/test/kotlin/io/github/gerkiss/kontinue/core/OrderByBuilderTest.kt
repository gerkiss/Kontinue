package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.boundPlan
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.core.helpers.sortField
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueCodec
import kotlin.test.Test
import kotlin.test.assertEquals

class OrderByBuilderTest {

    private val builder = DefaultOrderByBuilder

    private val idField = sortField(
        name = "id",
        valueCodec = toStringValueCodec(String::toInt)
    )

    private val nameField = sortField(
        name = "name",
        valueCodec = toStringValueCodec(String::toString)
    )

    private val scoreField = sortField(
        reference = sortFieldReferenceStub(isNullable = true),
        name = "score",
        valueCodec = toStringValueCodec(String::toDouble)
    )

    // region empty plan

    @Test
    fun `given no bound fields, when built, then orderBy is empty`() {
        val result = builder.build(paginationConfig(), boundPlan())

        assertEquals(emptyList(), result)
    }

    // endregion

    // region non-nullable field

    @Test
    fun `given non-nullable bound field ascending, when built, then orderBy has its column ascending only`() {
        val bound = BoundSortField(
            sort = sort("id", SortDirection.ASC),
            field = idField
        )

        val result = builder.build(paginationConfig(), boundPlan(bound))

        val expected = listOf(OrderTerm(idField, SortDirection.ASC, nulls = null))
        assertEquals(expected, result)
    }

    @Test
    fun `given non-nullable bound field descending, when built, then orderBy has its column descending only`() {
        val bound = BoundSortField(
            sort = sort("id", SortDirection.DESC),
            field = idField
        )

        val result = builder.build(paginationConfig(), boundPlan(bound))

        val expected = listOf(OrderTerm(idField, SortDirection.DESC, nulls = null))
        assertEquals(expected, result)
    }

    // endregion

    // region nullable field

    @Test
    fun `given nullable bound field ascending and NULLS_LAST, when built, then orderBy places its nulls last`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = scoreField
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val result = builder.build(config, boundPlan(bound))

        val expected = listOf(OrderTerm(scoreField, SortDirection.ASC, nulls = NullSortOrder.NULLS_LAST))
        assertEquals(expected, result)
    }

    @Test
    fun `given nullable bound field ascending and NULLS_FIRST, when built, then orderBy places its nulls first`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = scoreField
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_FIRST }

        val result = builder.build(config, boundPlan(bound))

        val expected = listOf(OrderTerm(scoreField, SortDirection.ASC, nulls = NullSortOrder.NULLS_FIRST))
        assertEquals(expected, result)
    }

    @Test
    fun `given nullable bound field descending and NULLS_LAST, when built, then orderBy places its nulls last`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = scoreField
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val result = builder.build(config, boundPlan(bound))

        val expected = listOf(OrderTerm(scoreField, SortDirection.DESC, nulls = NullSortOrder.NULLS_LAST))
        assertEquals(expected, result)
    }

    @Test
    fun `given nullable bound field descending and NULLS_FIRST, when built, then orderBy places its nulls first`() {
        val bound = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = scoreField
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_FIRST }

        val result = builder.build(config, boundPlan(bound))

        val expected = listOf(OrderTerm(scoreField, SortDirection.DESC, nulls = NullSortOrder.NULLS_FIRST))
        assertEquals(expected, result)
    }

    // endregion

    // region multiple fields

    @Test
    fun `given non-nullable and nullable bound fields, when built, then each gets one entry in plan order`() {
        val boundName = BoundSortField(
            sort = sort("name", SortDirection.DESC),
            field = nameField
        )
        val boundScore = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = scoreField
        )
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val result = builder.build(config, boundPlan(boundName, boundScore))

        val expected = listOf(
            OrderTerm(nameField, SortDirection.DESC, nulls = null),
            OrderTerm(scoreField, SortDirection.ASC, nulls = NullSortOrder.NULLS_LAST)
        )
        assertEquals(expected, result)
    }

    // endregion
}
