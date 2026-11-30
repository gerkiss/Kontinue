package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateAlgebra
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.assertBoundSortField
import io.github.gerkiss.kontinue.core.helpers.boundPlan
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.assertComparison
import io.github.gerkiss.kontinue.exposed.stubs.lexicographicPredicateBuilderStub
import io.github.gerkiss.kontinue.exposed.stubs.predicateAlgebraStub
import org.jetbrains.exposed.v1.core.GreaterEqOp
import org.jetbrains.exposed.v1.core.LessEqOp
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.eq
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame

private object WhereClauseTable : Table("where_clause_table") {
    val id = integer("id")
    val score = double("score").nullable()
}

private class Conjunction(val leading: Op<Boolean>, val rest: Op<Boolean>)

class WhereClauseBuilderTest {

    /** The components the builder hands to the predicate builder for [plan]. */
    private fun componentsFor(
        plan: BoundSortPlan,
        config: PaginationConfig = paginationConfig()
    ): List<ExposedComponent> {
        var components: List<ExposedComponent>? = null
        val builder = DefaultWhereClauseBuilder(
            predicateBuilder = lexicographicPredicateBuilderStub {
                onBuild = {
                    components = it
                    Op.TRUE
                }
            }
        )

        builder.build(config, plan)

        return assertNotNull(components, "The predicate builder was never called")
    }

    /** What the builder returns for [plan] when the predicate builder returns [predicate]. */
    private fun resultFor(
        plan: BoundSortPlan,
        predicate: Op<Boolean>?,
        config: PaginationConfig,
        algebra: PredicateAlgebra<Op<Boolean>> = predicateAlgebraStub()
    ): Op<Boolean>? = DefaultWhereClauseBuilder(
        algebra = algebra,
        predicateBuilder = lexicographicPredicateBuilderStub { onBuild = { predicate } }
    ).build(config, plan)

    /** The two operands the builder conjoined for [plan], or null when it conjoined nothing. */
    private fun conjunctionFor(
        plan: BoundSortPlan,
        predicate: Op<Boolean>,
        config: PaginationConfig
    ): Conjunction? {
        var conjunction: Conjunction? = null
        val algebra = predicateAlgebraStub {
            onAnd = { left, right ->
                conjunction = Conjunction(left, right)
                Op.TRUE
            }
        }

        resultFor(plan, predicate, config, algebra)

        return conjunction
    }

    // region empty plan

    @Test
    fun `given no bound fields, when built, then empty component list is passed to predicate builder`() {
        val components = componentsFor(boundPlan())

        assertEquals(emptyList(), components)
    }

    // endregion

    // region non-nullable column

    @Test
    fun `given non-nullable column with non-null pivot, when built, then a single ValueComponent is passed`() {
        val bound = BoundSortField(sort("id", pivotValue = "42"), sortField(WhereClauseTable.id))

        val components = componentsFor(boundPlan(bound))

        val component = assertIs<ValueComponent<*>>(components.single())
        assertBoundSortField(bound, component.field)
    }

    @Test
    fun `given non-nullable column with null pivot, when built, then InvalidCursorException is thrown`() {
        val bound = BoundSortField(sort("id", pivotValue = null), sortField(WhereClauseTable.id))

        val exception = assertFailsWith<InvalidCursorException> {
            componentsFor(boundPlan(bound))
        }

        assertContains(exception.message.orEmpty(), "where_clause_table.id")
    }

    // endregion

    // region nullable column

    @Test
    fun `given nullable column with non-null pivot, when built, then a single ValueComponent is passed`() {
        val bound = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))

        val components = componentsFor(boundPlan(bound))

        val component = assertIs<ValueComponent<*>>(components.single())
        assertBoundSortField(bound, component.field)
    }

    @Test
    fun `given nullable column with null pivot, when built, then a single ValueComponent is passed`() {
        val bound = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))

        val components = componentsFor(boundPlan(bound))

        val component = assertIs<ValueComponent<*>>(components.single())
        assertBoundSortField(bound, component.field)
    }

    @Test
    fun `given nullable column and NULLS_FIRST, when built, then its ValueComponent carries NULLS_FIRST`() {
        val bound = BoundSortField(sort("score", pivotValue = "1.0"), sortField(WhereClauseTable.score))
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_FIRST }

        val components = componentsFor(boundPlan(bound), config = config)

        val component = assertIs<ValueComponent<*>>(components.single())
        assertEquals(NullSortOrder.NULLS_FIRST, component.nullSortOrder)
    }

    @Test
    fun `given nullable column and NULLS_LAST, when built, then its ValueComponent carries NULLS_LAST`() {
        val bound = BoundSortField(sort("score", pivotValue = "1.0"), sortField(WhereClauseTable.score))
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val components = componentsFor(boundPlan(bound), config = config)

        val component = assertIs<ValueComponent<*>>(components.single())
        assertEquals(NullSortOrder.NULLS_LAST, component.nullSortOrder)
    }

    // endregion

    // region multiple sorts

    @Test
    fun `given two non-nullable sorts, when built, then two ValueComponents are passed in order`() {
        val bound1 = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "2"), sortField(WhereClauseTable.id))

        val components = componentsFor(boundPlan(bound1, bound2))

        assertEquals(2, components.size)
        val first = assertIs<ValueComponent<*>>(components[0])
        val second = assertIs<ValueComponent<*>>(components[1])
        assertBoundSortField(bound1, first.field)
        assertBoundSortField(bound2, second.field)
    }

    @Test
    fun `given non-nullable then nullable sort with null pivot, when built, then one ValueComponent per sort is passed in order`() {
        val bound1 = BoundSortField(sort("id", pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))

        val components = componentsFor(boundPlan(bound1, bound2))

        assertEquals(2, components.size)
        val first = assertIs<ValueComponent<*>>(components[0])
        val second = assertIs<ValueComponent<*>>(components[1])
        assertBoundSortField(bound1, first.field)
        assertBoundSortField(bound2, second.field)
    }

    // endregion

    // region predicate mode

    @Test
    fun `given a non-nullable first sort ascending and the FAST predicate mode, when built, then the predicate is led by a greater-or-equal bound on it`() {
        val bound = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val predicate = WhereClauseTable.id eq 99

        val conjunction = assertNotNull(conjunctionFor(boundPlan(bound), predicate, config))

        assertComparison<GreaterEqOp>(WhereClauseTable.id, 42, conjunction.leading)
        assertSame(predicate, conjunction.rest)
    }

    @Test
    fun `given a non-nullable first sort descending and the FAST predicate mode, when built, then the predicate is led by a less-or-equal bound on it`() {
        val bound = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val predicate = WhereClauseTable.id eq 99

        val conjunction = assertNotNull(conjunctionFor(boundPlan(bound), predicate, config))

        assertComparison<LessEqOp>(WhereClauseTable.id, 42, conjunction.leading)
        assertSame(predicate, conjunction.rest)
    }

    @Test
    fun `given two non-nullable sorts and the FAST predicate mode, when built, then only the first one gets a bound`() {
        val first = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "1"), sortField(WhereClauseTable.id))
        val second = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "2"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val predicate = WhereClauseTable.id eq 99

        val conjunction = assertNotNull(conjunctionFor(boundPlan(first, second), predicate, config))

        assertComparison<GreaterEqOp>(WhereClauseTable.id, 1, conjunction.leading)
        assertSame(predicate, conjunction.rest)
    }

    @Test
    fun `given a nullable first sort ascending with non-null pivot, NULLS_FIRST and the FAST predicate mode, when built, then the predicate is led by a greater-or-equal bound on it`() {
        val bound = BoundSortField(sort("score", SortDirection.ASC, pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val config = paginationConfig {
            predicateMode = PredicateMode.FAST
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val predicate = WhereClauseTable.id eq 99

        val conjunction = assertNotNull(conjunctionFor(boundPlan(bound), predicate, config))

        assertComparison<GreaterEqOp>(WhereClauseTable.score, 3.14, conjunction.leading)
        assertSame(predicate, conjunction.rest)
    }

    @Test
    fun `given a nullable first sort with null pivot, NULLS_FIRST and the FAST predicate mode, when built, then the predicate is returned without a bound`() {
        val bound = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))
        val config = paginationConfig {
            predicateMode = PredicateMode.FAST
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val predicate = WhereClauseTable.id eq 99

        val result = resultFor(boundPlan(bound), predicate, config)

        assertSame(predicate, result)
    }

    @Test
    fun `given a nullable first sort with non-null pivot, NULLS_LAST and the FAST predicate mode, when built, then the predicate is returned without a bound`() {
        val bound = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val config = paginationConfig {
            predicateMode = PredicateMode.FAST
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val predicate = WhereClauseTable.id eq 99

        val result = resultFor(boundPlan(bound), predicate, config)

        assertSame(predicate, result)
    }

    @Test
    fun `given a predicate builder that narrows nothing and the FAST predicate mode, when built, then no bound is added`() {
        val bound = BoundSortField(sort("id", pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }

        val result = resultFor(boundPlan(bound), predicate = null, config = config)

        assertNull(result)
    }

    @Test
    fun `given a non-nullable first sort ascending and the NORMAL predicate mode, when built, then the predicate is returned without a bound`() {
        val bound = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val predicate = WhereClauseTable.id eq 99

        val result = resultFor(boundPlan(bound), predicate, config)

        assertSame(predicate, result)
    }

    @Test
    fun `given a non-nullable first sort descending and the NORMAL predicate mode, when built, then the predicate is returned without a bound`() {
        val bound = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val predicate = WhereClauseTable.id eq 99

        val result = resultFor(boundPlan(bound), predicate, config)

        assertSame(predicate, result)
    }

    // endregion
}
