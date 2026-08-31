package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.helpers.assertHasExactlyOrderBy
import io.github.gerkiss.kontinue.exposed.helpers.assertOrderByAt
import io.github.gerkiss.kontinue.exposed.helpers.assertOrderByCount
import io.github.gerkiss.kontinue.exposed.helpers.assertOrderByIsEmpty
import io.github.gerkiss.kontinue.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OrderByBuilderTest {

    private fun boundPlan(vararg fields: BoundSortField<*>) = BoundSortPlan(
        normalizedSorts = fields.map { it.sort },
        fields = fields.toList(),
        ignoredSorts = emptyList()
    )

    // region orderBy expressions

    @Test
    fun `given no bound fields, when built, then orderBy is empty`() {
        val builder = DefaultOrderByBuilder(nullFlagSpecBuilderStub())

        val result = builder.build(paginationConfig(), boundPlan())

        result.assertOrderByIsEmpty()
    }

    @Test
    fun `given non-nullable bound field, when built, then orderBy has one column entry`() {
        val sort = SortSpec("id", SortDirection.DESC)
        val bound = BoundSortField(sort = sort, field = sortField(TestTable.id))
        val builder = DefaultOrderByBuilder(nullFlagSpecBuilderStub())

        val result = builder.build(paginationConfig(), boundPlan(bound))

        result.assertHasExactlyOrderBy(OrderByEntry(TestTable.id, SortOrder.DESC))
    }

    @Test
    fun `given non-nullable bound field, when built, then nullFlagSpecBuilder is never called`() {
        val sort = SortSpec("id", SortDirection.ASC)
        val bound = BoundSortField(sort = sort, field = sortField(TestTable.id))
        val builder = DefaultOrderByBuilder(
            nullFlagSpecBuilderStub {
                onBuild = { _, _, _ -> error("NullFlagSpecBuilder.build should not be called for non-nullable column") }
            }
        )

        val result = builder.build(paginationConfig(), boundPlan(bound))

        result.assertHasExactlyOrderBy(OrderByEntry(TestTable.id, SortOrder.ASC))
    }

    @Test
    fun `given nullable bound field and nullSortEnabled false, when built, then no null flag entry is added`() {
        val sort = SortSpec("score", SortDirection.ASC)
        val bound = BoundSortField(sort = sort, field = sortField(TestTable.score))
        val config = paginationConfig { nullSortEnabled = false }
        val builder = DefaultOrderByBuilder(
            nullFlagSpecBuilderStub {
                onBuild = { _, _, _ -> error("NullFlagSpecBuilder.build should not be called when null sorting is off") }
            }
        )

        val result = builder.build(config, boundPlan(bound))

        result.assertHasExactlyOrderBy(OrderByEntry(TestTable.score, SortOrder.ASC))
    }

    @Test
    fun `given non-nullable and nullable bound fields with nullSortEnabled true, when built, then nullable field gets a null flag entry before its column entry`() {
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
        val boundName = BoundSortField(SortSpec("name", SortDirection.DESC), sortField(TestTable.name))
        val boundScore = BoundSortField(SortSpec("score", SortDirection.ASC), sortField(TestTable.score))
        val config = paginationConfig { nullSortEnabled = true }

        val result = builder.build(config, boundPlan(boundName, boundScore))

        result.assertOrderByCount(3)
        result.assertOrderByAt(0, TestTable.name, SortOrder.DESC)
        result.assertOrderByAt(1, nullFlagExpression, SortOrder.ASC)
        result.assertOrderByAt(2, TestTable.score, SortOrder.ASC)
    }

    // endregion

    // region null flag arguments

    @Test
    fun `given nullable bound field, when built, then nullFlagSpecBuilder is called with the configured null sort order and a null pivot`() {
        var capturedSortOrder: NullSortOrder? = null
        var capturedPivotValue: Any? = "NOT_SET"
        val builder = DefaultOrderByBuilder(
            nullFlagSpecBuilderStub {
                onBuild = { _, sortOrder, pivotValue ->
                    capturedSortOrder = sortOrder
                    capturedPivotValue = pivotValue
                    NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0))
                }
            }
        )
        val bound = BoundSortField(SortSpec("score", SortDirection.ASC, "3.14"), sortField(TestTable.score))
        val config = paginationConfig {
            nullSortEnabled = true
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }

        builder.build(config, boundPlan(bound))

        assertEquals(NullSortOrder.NULLS_FIRST, capturedSortOrder)
        assertNull(capturedPivotValue, "ORDER BY places all null rows together, so it has no pivot")
    }

    // endregion
}
