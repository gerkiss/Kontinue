package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortDirection
import me.gkiss01.pagination.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.*
import kotlin.test.Test
import kotlin.test.assertEquals

class NullComponentTest {

    @Test
    fun `given NullComponent, when eq, then expression equals pivotExpression`() {
        val expression = intLiteral(0)
        val pivot = intLiteral(1)
        val component = NullComponent(NullFlagSpec(expression, SortDirection.ASC, pivot))

        withDatabaseContext {
            val expected = (expression eq pivot).toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given NullComponent with ASC direction, when after, then expression is greater than pivotExpression`() {
        val expression = intLiteral(0)
        val pivot = intLiteral(1)
        val component = NullComponent(NullFlagSpec(expression, SortDirection.ASC, pivot))

        withDatabaseContext {
            val expected = expression.greater(pivot).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given NullComponent with DESC direction, when after, then expression is less than pivotExpression`() {
        val expression = intLiteral(0)
        val pivot = intLiteral(1)
        val component = NullComponent(NullFlagSpec(expression, SortDirection.DESC, pivot))

        withDatabaseContext {
            val expected = expression.less(pivot).toString()
            assertEquals(expected, component.after().toString())
        }
    }
}