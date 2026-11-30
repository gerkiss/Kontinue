package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.isNotNull
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.core.or
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private object ComponentTable : Table("component_table") {
    val rank = double("rank")
    val score = double("score").nullable()
}

class ValueComponentTest {

    // region eq

    @Test
    fun `given non-null pivot, when eq, then column equals pivot`() {
        val field = BoundSortField(
            sort = sort("score", pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = (ComponentTable.score eq 3.14).toString()

            val predicate = component.eq()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given null pivot, when eq, then column isNull`() {
        val field = BoundSortField(
            sort = sort("score"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = ComponentTable.score.isNull().toString()

            val predicate = component.eq()

            assertEquals(expected, predicate.toString())
        }
    }

    // endregion

    // region after, non-nullable column

    @Test
    fun `given non-nullable column ascending and NULLS_LAST, when after, then column is greater than pivot`() {
        val field = BoundSortField(
            sort = sort("rank", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.rank)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = ComponentTable.rank.greater(3.14).toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given non-nullable column descending and NULLS_LAST, when after, then column is less than pivot`() {
        val field = BoundSortField(
            sort = sort("rank", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.rank)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = ComponentTable.rank.less(3.14).toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    // endregion

    // region after, nullable column

    @Test
    fun `given nullable column ascending with non-null pivot and NULLS_FIRST, when after, then column is greater than pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        withDatabaseContext {
            val expected = ComponentTable.score.greater(3.14).toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given nullable column descending with non-null pivot and NULLS_FIRST, when after, then column is less than pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        withDatabaseContext {
            val expected = ComponentTable.score.less(3.14).toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given nullable column ascending with non-null pivot and NULLS_LAST, when after, then column is greater than pivot or null`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = (ComponentTable.score.greater(3.14) or ComponentTable.score.isNull()).toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given nullable column descending with non-null pivot and NULLS_LAST, when after, then column is less than pivot or null`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = (ComponentTable.score.less(3.14) or ComponentTable.score.isNull()).toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given nullable column ascending with null pivot and NULLS_FIRST, when after, then column isNotNull`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        withDatabaseContext {
            val expected = ComponentTable.score.isNotNull().toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given nullable column descending with null pivot and NULLS_FIRST, when after, then column isNotNull`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        withDatabaseContext {
            val expected = ComponentTable.score.isNotNull().toString()

            val predicate = component.after()

            assertEquals(expected, predicate.toString())
        }
    }

    @Test
    fun `given nullable column ascending with null pivot and NULLS_LAST, when after, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        assertNull(component.after())
    }

    @Test
    fun `given nullable column descending with null pivot and NULLS_LAST, when after, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        assertNull(component.after())
    }

    // endregion

    // region atOrAfter, non-nullable column

    @Test
    fun `given non-nullable column ascending and NULLS_LAST, when atOrAfter, then column is greater than or equal to pivot`() {
        val field = BoundSortField(
            sort = sort("rank", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.rank)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = ComponentTable.rank.greaterEq(3.14).toString()

            val bound = component.atOrAfter()

            assertEquals(expected, bound.toString())
        }
    }

    @Test
    fun `given non-nullable column descending and NULLS_LAST, when atOrAfter, then column is less than or equal to pivot`() {
        val field = BoundSortField(
            sort = sort("rank", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.rank)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        withDatabaseContext {
            val expected = ComponentTable.rank.lessEq(3.14).toString()

            val bound = component.atOrAfter()

            assertEquals(expected, bound.toString())
        }
    }

    // endregion

    // region atOrAfter, nullable column

    @Test
    fun `given nullable column ascending with non-null pivot and NULLS_FIRST, when atOrAfter, then column is greater than or equal to pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        withDatabaseContext {
            val expected = ComponentTable.score.greaterEq(3.14).toString()

            val bound = component.atOrAfter()

            assertEquals(expected, bound.toString())
        }
    }

    @Test
    fun `given nullable column descending with non-null pivot and NULLS_FIRST, when atOrAfter, then column is less than or equal to pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        withDatabaseContext {
            val expected = ComponentTable.score.lessEq(3.14).toString()

            val bound = component.atOrAfter()

            assertEquals(expected, bound.toString())
        }
    }

    @Test
    fun `given nullable column ascending with non-null pivot and NULLS_LAST, when atOrAfter, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        assertNull(component.atOrAfter())
    }

    @Test
    fun `given nullable column descending with non-null pivot and NULLS_LAST, when atOrAfter, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        assertNull(component.atOrAfter())
    }

    @Test
    fun `given nullable column ascending with null pivot and NULLS_FIRST, when atOrAfter, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        assertNull(component.atOrAfter())
    }

    @Test
    fun `given nullable column descending with null pivot and NULLS_FIRST, when atOrAfter, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_FIRST)

        assertNull(component.atOrAfter())
    }

    @Test
    fun `given nullable column ascending with null pivot and NULLS_LAST, when atOrAfter, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        assertNull(component.atOrAfter())
    }

    @Test
    fun `given nullable column descending with null pivot and NULLS_LAST, when atOrAfter, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field, nullSortOrder = NullSortOrder.NULLS_LAST)

        assertNull(component.atOrAfter())
    }

    // endregion
}
