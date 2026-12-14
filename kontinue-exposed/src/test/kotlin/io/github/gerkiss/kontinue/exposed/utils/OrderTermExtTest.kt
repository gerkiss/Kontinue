package io.github.gerkiss.kontinue.exposed.utils

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.OrderTerm
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.exposed.sortField
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import kotlin.test.Test
import kotlin.test.assertEquals

private object OrderTermTable : Table("order_term_table") {
    val id = integer("id")
    val score = double("score").nullable()
}

class OrderTermExtTest {

    // region term without null placement

    @Test
    fun `given an ascending term without null placement, when rendered, then its column is sorted ascending`() {
        val term = OrderTerm(
            field = sortField(OrderTermTable.id),
            direction = SortDirection.ASC,
            nulls = null
        )

        val rendered = term.toExposedOrderBy()

        assertEquals(OrderTermTable.id to SortOrder.ASC, rendered)
    }

    @Test
    fun `given a descending term without null placement, when rendered, then its column is sorted descending`() {
        val term = OrderTerm(
            field = sortField(OrderTermTable.id),
            direction = SortDirection.DESC,
            nulls = null
        )

        val rendered = term.toExposedOrderBy()

        assertEquals(OrderTermTable.id to SortOrder.DESC, rendered)
    }

    // endregion

    // region term with null placement

    @Test
    fun `given an ascending term and NULLS_FIRST, when rendered, then its nulls are placed first`() {
        val term = OrderTerm(
            field = sortField(OrderTermTable.score),
            direction = SortDirection.ASC,
            nulls = NullSortOrder.NULLS_FIRST
        )

        val rendered = term.toExposedOrderBy()

        assertEquals(OrderTermTable.score to SortOrder.ASC_NULLS_FIRST, rendered)
    }

    @Test
    fun `given an ascending term and NULLS_LAST, when rendered, then its nulls are placed last`() {
        val term = OrderTerm(
            field = sortField(OrderTermTable.score),
            direction = SortDirection.ASC,
            nulls = NullSortOrder.NULLS_LAST
        )

        val rendered = term.toExposedOrderBy()

        assertEquals(OrderTermTable.score to SortOrder.ASC_NULLS_LAST, rendered)
    }

    @Test
    fun `given a descending term and NULLS_FIRST, when rendered, then its nulls are placed first`() {
        val term = OrderTerm(
            field = sortField(OrderTermTable.score),
            direction = SortDirection.DESC,
            nulls = NullSortOrder.NULLS_FIRST
        )

        val rendered = term.toExposedOrderBy()

        assertEquals(OrderTermTable.score to SortOrder.DESC_NULLS_FIRST, rendered)
    }

    @Test
    fun `given a descending term and NULLS_LAST, when rendered, then its nulls are placed last`() {
        val term = OrderTerm(
            field = sortField(OrderTermTable.score),
            direction = SortDirection.DESC,
            nulls = NullSortOrder.NULLS_LAST
        )

        val rendered = term.toExposedOrderBy()

        assertEquals(OrderTermTable.score to SortOrder.DESC_NULLS_LAST, rendered)
    }

    // endregion
}
