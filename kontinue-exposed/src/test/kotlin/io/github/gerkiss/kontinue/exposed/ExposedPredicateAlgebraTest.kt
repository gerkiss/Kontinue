package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.DefaultLexicographicPredicateBuilder
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.or
import kotlin.test.Test
import kotlin.test.assertEquals

private object AlgebraTable : Table("algebra_table") {
    val id = integer("id")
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
 * and what a single component renders as is `ValueComponentTest`.
 */
class ExposedPredicateAlgebraTest {

    private val builder = DefaultLexicographicPredicateBuilder(ExposedPredicateAlgebra)

    private fun build(vararg components: ExposedComponent) = builder.build(components.toList())

    private fun <T : Comparable<T>> value(field: SortField<T>, direction: SortDirection, pivot: String?) =
        ValueComponent(BoundSortField(sort(field.name, direction, pivot), field), nullSortOrder = NullSortOrder.NULLS_LAST)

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
     * The ordering from `DefaultLexicographicPredicateBuilder`'s documentation: `name ASC`, a nullable
     * `score ASC NULLS_LAST` and `id ASC`, with the pivot row `('Alice', 3.14, 7)`.
     */
    @Test
    fun `given name, a nullable score and id, when built, then each term is prefixed by the equalities before it`() {
        val name = value(sortField(AlgebraTable.name), SortDirection.ASC, pivot = "Alice")
        val score = value(sortField(AlgebraTable.score), SortDirection.ASC, pivot = "3.14")
        val id = value(sortField(AlgebraTable.id), SortDirection.ASC, pivot = "7")

        withDatabaseContext {
            val expected = (
                name.after()!!
                    or (name.eq() and score.after()!!)
                    or (name.eq() and (score.eq() and id.after()!!))
                ).toString()

            val predicate = build(name, score, id).toString()

            assertEquals(expected, predicate)
        }
    }

    // endregion
}
