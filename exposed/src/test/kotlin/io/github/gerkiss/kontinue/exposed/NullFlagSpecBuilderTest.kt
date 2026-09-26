package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.Case
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.intLiteral
import org.jetbrains.exposed.v1.core.isNull
import kotlin.test.Test
import kotlin.test.assertEquals

private object NullFlagTable : Table("null_flag_table") {
    val score = double("score").nullable()
}

class NullFlagSpecBuilderTest {

    private val builder = DefaultNullFlagSpecBuilder

    // region direction

    @Test
    fun `given NULLS_LAST sort order, when built, then direction is ASC`() {
        val spec = builder.build(NullFlagTable.score, NullSortOrder.NULLS_LAST, pivotValue = null)

        assertEquals(SortDirection.ASC, spec.direction)
    }

    @Test
    fun `given NULLS_FIRST sort order, when built, then direction is DESC`() {
        val spec = builder.build(NullFlagTable.score, NullSortOrder.NULLS_FIRST, pivotValue = null)

        assertEquals(SortDirection.DESC, spec.direction)
    }

    // endregion

    // region pivotExpression

    @Test
    fun `given null pivotValue, when built, then pivotExpression is 1`() {
        val spec = builder.build(NullFlagTable.score, NullSortOrder.NULLS_LAST, pivotValue = null)

        assertEquals(intLiteral(1), spec.pivotExpression)
    }

    @Test
    fun `given non-null pivotValue, when built, then pivotExpression is 0`() {
        val spec = builder.build(NullFlagTable.score, NullSortOrder.NULLS_LAST, pivotValue = 3.14)

        assertEquals(intLiteral(0), spec.pivotExpression)
    }

    // endregion

    // region expression SQL

    @Test
    fun `given nullable column, when built, then expression SQL is CASE WHEN col IS NULL THEN 1 ELSE 0 END`() {
        val spec = builder.build(NullFlagTable.score, NullSortOrder.NULLS_LAST, pivotValue = null)

        withDatabaseContext {
            val expected = Case()
                .When(NullFlagTable.score.isNull(), intLiteral(1))
                .Else(intLiteral(0))

            assertEquals(expected.toString(), spec.expression.toString())
        }
    }

    // endregion
}
