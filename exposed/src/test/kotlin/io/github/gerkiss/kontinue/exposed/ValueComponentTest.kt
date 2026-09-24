package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortSpec
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.jetbrains.exposed.v1.core.*
import org.jetbrains.exposed.v1.core.Table

private object ComponentTable : Table("component_table") {
    val score = double("score").nullable()
}

class ValueComponentTest {

    @Test
    fun `given ValueComponent with non-null pivot, when eq, then column equals pivotValue`() {
        val field = BoundSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = "3.14"),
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
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = ComponentTable.score.isNull().toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with ASC direction and non-null pivot, when after, then column is greater than pivot`() {
        val field = BoundSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = "3.14"),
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
            sort = SortSpec(field = "score", direction = SortDirection.DESC, pivotValue = "3.14"),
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
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(ComponentTable.score)
        )
        val component = ValueComponent(field)

        assertNull(component.after())
    }
}