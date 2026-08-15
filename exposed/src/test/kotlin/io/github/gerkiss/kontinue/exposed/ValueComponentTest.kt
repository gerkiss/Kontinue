package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.ResolvedSortField
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortSpec
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.stubs.columnValueMapperStub
import org.jetbrains.exposed.v1.core.*
import kotlin.test.Test
import kotlin.test.assertEquals

class ValueComponentTest {

    @Test
    fun `given ValueComponent with non-null pivot, when eq, then column equals pivotValue`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = (TestTable.score eq 3.14).toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when eq, then column isNull`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = TestTable.score.isNull().toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with ASC direction and non-null pivot, when after, then column is greater than pivot`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = TestTable.score.greater(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with DESC direction and non-null pivot, when after, then column is less than pivot`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.DESC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = TestTable.score.less(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when after, then result is FALSE`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val component = ValueComponent(field)

        assertEquals(Op.FALSE, component.after())
    }
}