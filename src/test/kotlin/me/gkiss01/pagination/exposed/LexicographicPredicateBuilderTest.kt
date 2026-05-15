package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortDirection
import me.gkiss01.pagination.exposed.helpers.TestTable
import me.gkiss01.pagination.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.*
import kotlin.test.Test
import kotlin.test.assertEquals

class LexicographicPredicateBuilderTest {

    private fun build(components: List<ComparableComponent>) =
        DefaultLexicographicPredicateBuilder.build(components)

    // region NullFlagComponent

    @Test
    fun `given NullFlagComponent, when eq, then expression equals pivotExpression`() {
        val expression = intLiteral(0)
        val pivot = intLiteral(1)
        val component = NullFlagComponent(expression, SortDirection.ASC, pivot)

        withDatabaseContext {
            val expected = (expression eq pivot).toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given NullFlagComponent with ASC direction, when after, then expression is greater than pivotExpression`() {
        val expression = intLiteral(0)
        val pivot = intLiteral(1)
        val component = NullFlagComponent(expression, SortDirection.ASC, pivot)

        withDatabaseContext {
            val expected = expression.greater(pivot).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given NullFlagComponent with DESC direction, when after, then expression is less than pivotExpression`() {
        val expression = intLiteral(0)
        val pivot = intLiteral(1)
        val component = NullFlagComponent(expression, SortDirection.DESC, pivot)

        withDatabaseContext {
            val expected = expression.less(pivot).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    // endregion

    // region ValueComponent

    @Test
    fun `given ValueComponent with non-null pivot, when eq, then column equals pivotValue`() {
        val component = ValueComponent(TestTable.score, SortDirection.ASC, 3.14)

        withDatabaseContext {
            val expected = (TestTable.score eq 3.14).toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when eq, then column isNull`() {
        val component = ValueComponent(TestTable.score, SortDirection.ASC, null)

        withDatabaseContext {
            val expected = TestTable.score.isNull().toString()
            assertEquals(expected, component.eq().toString())
        }
    }

    @Test
    fun `given ValueComponent with ASC direction and non-null pivot, when after, then column is greater than pivot`() {
        val component = ValueComponent(TestTable.score, SortDirection.ASC, 3.14)

        withDatabaseContext {
            val expected = TestTable.score.greater(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with DESC direction and non-null pivot, when after, then column is less than pivot`() {
        val component = ValueComponent(TestTable.score, SortDirection.DESC, 3.14)

        withDatabaseContext {
            val expected = TestTable.score.less(3.14).toString()
            assertEquals(expected, component.after().toString())
        }
    }

    @Test
    fun `given ValueComponent with null pivot, when after, then result is FALSE`() {
        val component = ValueComponent(TestTable.score, SortDirection.ASC, null)

        assertEquals(Op.FALSE, component.after())
    }

    // endregion

    // region build – non-null pivot cases

    @Test
    fun `given empty component list, when predicate built, then result is TRUE`() {
        assertEquals(Op.TRUE, build(emptyList()))
    }

    @Test
    fun `given single component, when predicate built, then result is (a_after)`() {
        val component = ValueComponent(TestTable.score, SortDirection.ASC, 3.14)

        withDatabaseContext {
            val expected = component.after().toString()
            assertEquals(expected, build(listOf(component)).toString())
        }
    }

    @Test
    fun `given two components, when predicate built, then result is (a_after) OR (a_eq AND b_after)`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, 1.0)
        val b = ValueComponent(TestTable.rating, SortDirection.DESC, 2.0)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and b.after())).toString()
            assertEquals(expected, build(listOf(a, b)).toString())
        }
    }

    @Test
    fun `given three components with non-null pivots, when predicate built, then result is (a_after) OR (a_eq AND b_after) OR (a_eq AND b_eq AND c_after)`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, 1.0)
        val b = ValueComponent(TestTable.rating, SortDirection.DESC, 2.0)
        val c = ValueComponent(TestTable.rank, SortDirection.ASC, 3.0)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and b.after()) or (a.eq() and b.eq() and c.after())).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    // endregion

    // region build – null pivot cases

    @Test
    fun `given single component with null pivot, when predicate built, then result is TRUE`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, null)

        assertEquals(Op.TRUE, build(listOf(a)))
    }

    @Test
    fun `given two components where a has null pivot, when predicate built, then result is (a_eq AND b_after)`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, null)
        val b = ValueComponent(TestTable.rating, SortDirection.ASC, 1.0)

        withDatabaseContext {
            val expected = (a.eq() and b.after()).toString()
            assertEquals(expected, build(listOf(a, b)).toString())
        }
    }

    @Test
    fun `given two components where b has null pivot, when predicate built, then result is (a_after)`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, 1.0)
        val b = ValueComponent(TestTable.rating, SortDirection.ASC, null)

        withDatabaseContext {
            val expected = a.after().toString()
            assertEquals(expected, build(listOf(a, b)).toString())
        }
    }

    @Test
    fun `given two components where both have null pivot, when predicate built, then result is TRUE`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, null)
        val b = ValueComponent(TestTable.rating, SortDirection.ASC, null)

        assertEquals(Op.TRUE, build(listOf(a, b)))
    }

    @Test
    fun `given two components where both have null pivot, when NullFlagComponents used instead, then result is not TRUE`() {
        val nullFlagA = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))
        val nullFlagB = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))

        withDatabaseContext {
            val expected = (nullFlagA.after() or (nullFlagA.eq() and nullFlagB.after())).toString()
            assertEquals(expected, build(listOf(nullFlagA, nullFlagB)).toString())
        }
    }

    @Test
    fun `given three components where a has null pivot, when predicate built, then result is (a_eq AND b_after) OR (a_eq AND b_eq AND c_after)`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, null)
        val b = ValueComponent(TestTable.rating, SortDirection.ASC, 1.0)
        val c = ValueComponent(TestTable.rank, SortDirection.DESC, 2.0)

        withDatabaseContext {
            val expected = ((a.eq() and b.after()) or (a.eq() and (b.eq() and c.after()))).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    @Test
    fun `given three components where b has null pivot, when predicate built, then result is (a_after) OR (a_eq AND b_eq AND c_after)`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, 1.0)
        val b = ValueComponent(TestTable.rating, SortDirection.ASC, null)
        val c = ValueComponent(TestTable.rank, SortDirection.DESC, 2.0)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and (b.eq() and c.after()))).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    @Test
    fun `given three components where c has null pivot, when predicate built, then result is (a_after) OR (a_eq AND b_after)`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, 1.0)
        val b = ValueComponent(TestTable.rating, SortDirection.DESC, 2.0)
        val c = ValueComponent(TestTable.rank, SortDirection.ASC, null)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and b.after())).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    @Test
    fun `given three components where all have null pivot, when predicate built, then result is TRUE`() {
        val a = ValueComponent(TestTable.score, SortDirection.ASC, null)
        val b = ValueComponent(TestTable.rating, SortDirection.ASC, null)
        val c = ValueComponent(TestTable.rank, SortDirection.ASC, null)

        assertEquals(Op.TRUE, build(listOf(a, b, c)))
    }

    @Test
    fun `given three components where all have null pivot, when NullFlagComponents used instead, then result is not TRUE`() {
        val nullFlagA = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))
        val nullFlagB = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))
        val nullFlagC = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))

        withDatabaseContext {
            val expected = (
                    nullFlagA.after()
                            or (nullFlagA.eq() and nullFlagB.after())
                            or (nullFlagA.eq() and (nullFlagB.eq() and nullFlagC.after()))
                    )
                .toString()
            assertEquals(expected, build(listOf(nullFlagA, nullFlagB, nullFlagC)).toString())
        }
    }

    // endregion

    // region build – mixed nullable and non-nullable columns

    @Test
    fun `given single nullable column with null pivot, when predicate built, then result is (nullFlag_after)`() {
        val nullFlag = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(1))

        withDatabaseContext {
            val expected = nullFlag.after().toString()
            assertEquals(expected, build(listOf(nullFlag)).toString())
        }
    }

    @Test
    fun `given single nullable column with non-null pivot, when predicate built, then result is (nullFlag_after) OR (nullFlag_eq AND value_after)`() {
        val nullFlag = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))
        val value = ValueComponent(TestTable.score, SortDirection.ASC, 3.14)

        withDatabaseContext {
            val expected = (nullFlag.after() or (nullFlag.eq() and value.after())).toString()
            assertEquals(expected, build(listOf(nullFlag, value)).toString())
        }
    }

    @Test
    fun `given non-nullable then nullable column with null pivot, when predicate built, then result is (a_after) OR (a_eq AND nullFlag_after)`() {
        val nameValue = ValueComponent(TestTable.name.asComparableColumn(), SortDirection.ASC, "Alice")
        val scoreNullFlag = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(1))

        withDatabaseContext {
            val expected = (nameValue.after() or (nameValue.eq() and scoreNullFlag.after())).toString()
            assertEquals(expected, build(listOf(nameValue, scoreNullFlag)).toString())
        }
    }

    @Test
    fun `given non-nullable then nullable column with non-null pivot, when predicate built, then result is (a_after) OR (a_eq AND nullFlag_after) OR (a_eq AND nullFlag_eq AND value_after)`() {
        val nameValue = ValueComponent(TestTable.name.asComparableColumn(), SortDirection.ASC, "Alice")
        val scoreNullFlag = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))
        val scoreValue = ValueComponent(TestTable.score, SortDirection.ASC, 3.14)

        withDatabaseContext {
            val expected = (
                    nameValue.after()
                            or (nameValue.eq() and scoreNullFlag.after())
                            or (nameValue.eq() and (scoreNullFlag.eq() and scoreValue.after()))
                    )
                .toString()
            assertEquals(expected, build(listOf(nameValue, scoreNullFlag, scoreValue)).toString())
        }
    }

    @Test
    fun `given nullable column with null pivot then non-nullable, when predicate built, then result is (nullFlag_after) OR (nullFlag_eq AND b_after)`() {
        val scoreNullFlag = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(1))
        val nameValue = ValueComponent(TestTable.name.asComparableColumn(), SortDirection.ASC, "Alice")

        withDatabaseContext {
            val expected = (scoreNullFlag.after() or (scoreNullFlag.eq() and nameValue.after())).toString()
            assertEquals(expected, build(listOf(scoreNullFlag, nameValue)).toString())
        }
    }

    @Test
    fun `given nullable column with non-null pivot then non-nullable, when predicate built, then result is (nullFlag_after) OR (nullFlag_eq AND value_after) OR (nullFlag_eq AND value_eq AND b_after)`() {
        val scoreNullFlag = NullFlagComponent(intLiteral(1), SortDirection.ASC, intLiteral(0))
        val scoreValue = ValueComponent(TestTable.score, SortDirection.ASC, 3.14)
        val nameValue = ValueComponent(TestTable.name.asComparableColumn(), SortDirection.ASC, "Alice")

        withDatabaseContext {
            val expected = (
                    scoreNullFlag.after()
                            or (scoreNullFlag.eq() and scoreValue.after())
                            or (scoreNullFlag.eq() and (scoreValue.eq() and nameValue.after()))
                    )
                .toString()
            assertEquals(expected, build(listOf(scoreNullFlag, scoreValue, nameValue)).toString())
        }
    }

    // endregion
}