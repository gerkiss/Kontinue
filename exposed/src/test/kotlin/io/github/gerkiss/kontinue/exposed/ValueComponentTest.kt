package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortSpec
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ValueComponentTest {

    @Test
    fun `given ValueComponent with non-null pivot, when eq, then column equals pivotValue`() {
        val field = BoundSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(TestTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = (TestTable.score eq 3.14).toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when eq, then column isNull`() {
        val field = BoundSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = TestTable.score.isNull().toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with ASC direction and non-null pivot, when after, then column is greater than pivot`() {
        val field = BoundSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC, pivotValue = "3.14"),
            field = sortField(TestTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = TestTable.score.greater(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with DESC direction and non-null pivot, when after, then column is less than pivot`() {
        val field = BoundSortField(
            sort = SortSpec(field = "score", direction = SortDirection.DESC, pivotValue = "3.14"),
            field = sortField(TestTable.score)
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = TestTable.score.less(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when after, then no comparison is produced`() {
        val field = BoundSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score)
        )
        val component = ValueComponent(field)

        assertNull(component.after())
    }
}