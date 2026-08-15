package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.ResolvedSortField
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortSpec
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.stubs.columnValueMapperStub
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.intLiteral
import org.jetbrains.exposed.v1.core.or
import kotlin.test.Test
import kotlin.test.assertEquals

class LexicographicPredicateBuilderTest {

    private fun build(components: List<ComparableComponent>) =
        DefaultLexicographicPredicateBuilder.build(components)

    // region build – non-null pivot cases

    @Test
    fun `given empty component list, when predicate built, then result is TRUE`() {
        assertEquals(Op.TRUE, build(emptyList()))
    }

    @Test
    fun `given single ValueComponent, when predicate built, then result is (a_after)`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )
        val component = ValueComponent(field)

        withDatabaseContext {
            val expected = component.after().toString()
            assertEquals(expected, build(listOf(component)).toString())
        }
    }

    @Test
    fun `given two ValueComponents, when predicate built, then result is (a_after) OR (a_eq AND b_after)`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.DESC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 2.0 } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and b.after())).toString()
            assertEquals(expected, build(listOf(a, b)).toString())
        }
    }

    @Test
    fun `given three ValueComponents with non-null pivots, when predicate built, then result is (a_after) OR (a_eq AND b_after) OR (a_eq AND b_eq AND c_after)`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.DESC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 2.0 } })
        )
        val fieldC = ResolvedSortField(
            sort = SortSpec(field = "rank", direction = SortDirection.ASC),
            field = sortField(TestTable.rank, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.0 } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)
        val c = ValueComponent(fieldC)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and b.after()) or (a.eq() and b.eq() and c.after())).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    // endregion

    // region build – null pivot cases

    @Test
    fun `given single ValueComponent with null pivot, when predicate built, then result is TRUE`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val component = ValueComponent(field)

        assertEquals(Op.TRUE, build(listOf(component)))
    }

    @Test
    fun `given two ValueComponents where a has null pivot, when predicate built, then result is (a_eq AND b_after)`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.ASC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)

        withDatabaseContext {
            val expected = (a.eq() and b.after()).toString()
            assertEquals(expected, build(listOf(a, b)).toString())
        }
    }

    @Test
    fun `given two ValueComponents where b has null pivot, when predicate built, then result is (a_after)`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.ASC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)

        withDatabaseContext {
            val expected = a.after().toString()
            assertEquals(expected, build(listOf(a, b)).toString())
        }
    }

    @Test
    fun `given two ValueComponents where both have null pivot, when predicate built, then result is TRUE`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.ASC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)

        assertEquals(Op.TRUE, build(listOf(a, b)))
    }

    @Test
    fun `given two NullComponents, when predicate built, then result is (a_after) OR (a_eq AND b_after)`() {
        val a = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))
        val b = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and b.after())).toString()
            assertEquals(expected, build(listOf(a, b)).toString())
        }
    }

    @Test
    fun `given three ValueComponents where a has null pivot, when predicate built, then result is (a_eq AND b_after) OR (a_eq AND b_eq AND c_after)`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.ASC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )
        val fieldC = ResolvedSortField(
            sort = SortSpec(field = "rank", direction = SortDirection.DESC),
            field = sortField(TestTable.rank, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 2.0 } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)
        val c = ValueComponent(fieldC)

        withDatabaseContext {
            val expected = ((a.eq() and b.after()) or (a.eq() and (b.eq() and c.after()))).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    @Test
    fun `given three ValueComponents where b has null pivot, when predicate built, then result is (a_after) OR (a_eq AND b_eq AND c_after)`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.ASC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val fieldC = ResolvedSortField(
            sort = SortSpec(field = "rank", direction = SortDirection.DESC),
            field = sortField(TestTable.rank, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 2.0 } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)
        val c = ValueComponent(fieldC)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and (b.eq() and c.after()))).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    @Test
    fun `given three ValueComponents where c has null pivot, when predicate built, then result is (a_after) OR (a_eq AND b_after)`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.DESC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 2.0 } })
        )
        val fieldC = ResolvedSortField(
            sort = SortSpec(field = "rank", direction = SortDirection.ASC),
            field = sortField(TestTable.rank, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)
        val c = ValueComponent(fieldC)

        withDatabaseContext {
            val expected = (a.after() or (a.eq() and b.after())).toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    @Test
    fun `given three ValueComponents where all have null pivot, when predicate built, then result is TRUE`() {
        val fieldA = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val fieldB = ResolvedSortField(
            sort = SortSpec(field = "rating", direction = SortDirection.ASC),
            field = sortField(TestTable.rating, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val fieldC = ResolvedSortField(
            sort = SortSpec(field = "rank", direction = SortDirection.ASC),
            field = sortField(TestTable.rank, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )
        val a = ValueComponent(fieldA)
        val b = ValueComponent(fieldB)
        val c = ValueComponent(fieldC)

        assertEquals(Op.TRUE, build(listOf(a, b, c)))
    }

    @Test
    fun `given three NullComponents, when predicate built, then result is (a_after) OR (a_eq AND b_after) OR (a_eq AND b_eq AND c_after)`() {
        val a = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))
        val b = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))
        val c = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        withDatabaseContext {
            val expected = (
                    a.after()
                            or (a.eq() and b.after())
                            or (a.eq() and (b.eq() and c.after()))
                    )
                .toString()
            assertEquals(expected, build(listOf(a, b, c)).toString())
        }
    }

    // endregion

    // region build – mixed nullable and non-nullable columns

    @Test
    fun `given single nullable column with null pivot, when predicate built, then result is (nullFlag_after)`() {
        val component = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(1)))

        withDatabaseContext {
            val expected = component.after().toString()
            assertEquals(expected, build(listOf(component)).toString())
        }
    }

    @Test
    fun `given single nullable column with non-null pivot, when predicate built, then result is (nullFlag_after) OR (nullFlag_eq AND value_after)`() {
        val field = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )
        val nullComponent = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))
        val valueComponent = ValueComponent(field)

        withDatabaseContext {
            val expected = (nullComponent.after() or (nullComponent.eq() and valueComponent.after())).toString()
            assertEquals(expected, build(listOf(nullComponent, valueComponent)).toString())
        }
    }

    @Test
    fun `given non-nullable then nullable column with null pivot, when predicate built, then result is (a_after) OR (a_eq AND nullFlag_after)`() {
        val nameField = ResolvedSortField(
            sort = SortSpec(field = "name", direction = SortDirection.ASC),
            field = sortField(TestTable.name, mapper = columnValueMapperStub { onValueFromString = { _, _ -> "Alice" } })
        )
        val nameValue = ValueComponent(nameField)
        val scoreNull = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(1)))

        withDatabaseContext {
            val expected = (nameValue.after() or (nameValue.eq() and scoreNull.after())).toString()
            assertEquals(expected, build(listOf(nameValue, scoreNull)).toString())
        }
    }

    @Test
    fun `given non-nullable then nullable column with non-null pivot, when predicate built, then result is (a_after) OR (a_eq AND nullFlag_after) OR (a_eq AND nullFlag_eq AND value_after)`() {
        val nameField = ResolvedSortField(
            sort = SortSpec(field = "name", direction = SortDirection.ASC),
            field = sortField(TestTable.name, mapper = columnValueMapperStub { onValueFromString = { _, _ -> "Alice" } })
        )
        val scoreField = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )
        val nameValue = ValueComponent(nameField)
        val scoreNull = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))
        val scoreValue = ValueComponent(scoreField)

        withDatabaseContext {
            val expected = (
                    nameValue.after()
                            or (nameValue.eq() and scoreNull.after())
                            or (nameValue.eq() and (scoreNull.eq() and scoreValue.after()))
                    )
                .toString()
            assertEquals(expected, build(listOf(nameValue, scoreNull, scoreValue)).toString())
        }
    }

    @Test
    fun `given nullable column with null pivot then non-nullable, when predicate built, then result is (nullFlag_after) OR (nullFlag_eq AND b_after)`() {
        val nameField = ResolvedSortField(
            sort = SortSpec(field = "name", direction = SortDirection.ASC),
            field = sortField(TestTable.name, mapper = columnValueMapperStub { onValueFromString = { _, _ -> "Alice" } })
        )
        val scoreNull = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(1)))
        val nameValue = ValueComponent(nameField)

        withDatabaseContext {
            val expected = (scoreNull.after() or (scoreNull.eq() and nameValue.after())).toString()
            assertEquals(expected, build(listOf(scoreNull, nameValue)).toString())
        }
    }

    @Test
    fun `given nullable column with non-null pivot then non-nullable, when predicate built, then result is (nullFlag_after) OR (nullFlag_eq AND value_after) OR (nullFlag_eq AND value_eq AND b_after)`() {
        val scoreField = ResolvedSortField(
            sort = SortSpec(field = "score", direction = SortDirection.ASC),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )
        val nameField = ResolvedSortField(
            sort = SortSpec(field = "name", direction = SortDirection.ASC),
            field = sortField(TestTable.name, mapper = columnValueMapperStub { onValueFromString = { _, _ -> "Alice" } })
        )
        val scoreNull = NullComponent(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))
        val scoreValue = ValueComponent(scoreField)
        val nameValue = ValueComponent(nameField)

        withDatabaseContext {
            val expected = (
                    scoreNull.after()
                            or (scoreNull.eq() and scoreValue.after())
                            or (scoreNull.eq() and (scoreValue.eq() and nameValue.after()))
                    )
                .toString()
            assertEquals(expected, build(listOf(scoreNull, scoreValue, nameValue)).toString())
        }
    }

    // endregion
}