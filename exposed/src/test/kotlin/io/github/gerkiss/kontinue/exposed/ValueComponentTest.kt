package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.isNull
import org.jetbrains.exposed.v1.core.less
import org.jetbrains.exposed.v1.core.lessEq
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

private object ComponentTable : Table("component_table") {
    val score = double("score").nullable()
}

class ValueComponentTest {

    // region eq

    @Test
    fun `given ValueComponent with non-null pivot, when eq, then column equals pivotValue`() {
        val field = BoundSortField(
            sort = sort("score", pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = (ComponentTable.score eq 3.14).toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when eq, then column isNull`() {
        val field = BoundSortField(
            sort = sort("score"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = ComponentTable.score.isNull().toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    // endregion

    // region after

    @Test
    fun `given ValueComponent with ASC direction and non-null pivot, when after, then column is greater than pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = ComponentTable.score.greater(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with DESC direction and non-null pivot, when after, then column is less than pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = ComponentTable.score.less(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when after, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        assertNull(component.after())
    }

    // endregion

    // region atOrAfter

    @Test
    fun `given ValueComponent with ASC direction and non-null pivot, when atOrAfter, then column is greater than or equal to pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = ComponentTable.score.greaterEq(3.14).toString()

            val bound = component.atOrAfter()

            assertEquals(expected, bound.toString())
        }
    }

    @Test
    fun `given ValueComponent with DESC direction and non-null pivot, when atOrAfter, then column is less than or equal to pivot`() {
        val field = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = ComponentTable.score.lessEq(3.14).toString()

            val bound = component.atOrAfter()

            assertEquals(expected, bound.toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when atOrAfter, then no comparison is produced`() {
        val field = BoundSortField(
            sort = sort("score"),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        assertNull(component.atOrAfter())
    }

    // endregion
}
