package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.DefaultLexicographicPredicateBuilder
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import kotlin.test.Test
import kotlin.test.assertEquals
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.intLiteral
import org.jetbrains.exposed.v1.core.or

private object AlgebraTable : Table("algebra_table") {
    val name = varchar("name", 255)
    val score = double("score").nullable()
    val rating = double("rating").nullable()
}

/**
 * How this module plugs into the core's lexicographic predicate builder: that
 * [ExposedPredicateAlgebra] combines terms with Exposed's own `and` and `or`, and that the
 * components compose into SQL a query can run.
 *
 * The shape of the disjunction itself is the core module's `LexicographicPredicateBuilderTest`,
 * and what a single component renders as is `NullComponentTest` and `ValueComponentTest`.
 */
class ExposedPredicateAlgebraTest {

    private val builder = DefaultLexicographicPredicateBuilder(ExposedPredicateAlgebra)

    private fun build(vararg components: ExposedComponent) = builder.build(components.toList())

    private fun <T : Comparable<T>> value(field: SortField<T>, direction: SortDirection, pivot: String?) =
        ValueComponent(BoundSortField(sort(field.name, direction, pivot), field))

    private fun nullFlag(direction: SortDirection = SortDirection.ASC, pivotIsNull: Boolean = false) =
        NullComponent(NullFlagSpec(intLiteral(1), direction, intLiteral(if (pivotIsNull) 1 else 0)))

    // region predicate algebra

    /**
     * The expectation is built with Exposed's own infix `and` and `or`, while the result goes
     * through [ExposedPredicateAlgebra], so swapping the two inside the algebra would fail here.
     */
    @Test
    fun `given two components, when built, then the algebra combines them with Exposed's own and-or`() {
        val a = value(sortField(AlgebraTable.score), SortDirection.ASC, pivot = "1.0")
        val b = value(sortField(AlgebraTable.rating), SortDirection.DESC, pivot = "2.0")

        withDatabaseContext {
            val expected = (a.after()!! or (a.eq() and b.after()!!)).toString()

            val predicate = build(a, b).toString()

            assertEquals(expected, predicate)
        }
    }

    // endregion

    // region documented example

    /**
     * A nullable sort field contributes two terms rather than one — the null flag that places the
     * null rows, and then the value itself — so following a non-nullable column it makes three in
     * all, each prefixed by the equalities of everything before it.
     */
    @Test
    fun `given a non-nullable column then a nullable one with a value, when built, then all three terms are present`() {
        val name = value(sortField(AlgebraTable.name), SortDirection.ASC, pivot = "Alice")
        val scoreFlag = nullFlag()
        val scoreValue = value(sortField(AlgebraTable.score), SortDirection.ASC, pivot = "3.14")

        withDatabaseContext {
            val expected = (
                name.after()!!
                    or (name.eq() and scoreFlag.after())
                    or (name.eq() and (scoreFlag.eq() and scoreValue.after()!!))
                ).toString()

            val predicate = build(name, scoreFlag, scoreValue).toString()

            assertEquals(expected, predicate)
        }
    }

    // endregion
}
