package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateAlgebra
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyBoundInOrder
import io.github.gerkiss.kontinue.core.helpers.boundPlan
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.stubs.lexicographicPredicateBuilderStub
import io.github.gerkiss.kontinue.exposed.stubs.predicateAlgebraStub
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
    val name = varchar("name", 50)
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
    fun `given no fields, when built, then an empty component list is passed to the predicate builder`() {
        val components = componentsFor(boundPlan())

        assertEquals(emptyList(), components)
    }

    // endregion

    // region non-nullable field

    @Test
    fun `given a non-nullable field with non-null pivot, when built, then a single ValueComponent is passed`() {
        val id = BoundSortField(sort("id", pivotValue = "42"), sortField(WhereClauseTable.id))

        val components = componentsFor(boundPlan(id))

        val fields = components.map { assertIs<ValueComponent<*>>(it).field }
        fields.assertHasOnlyBoundInOrder(id)
    }

    @Test
    fun `given a non-nullable field with null pivot, when built, then InvalidCursorException is thrown`() {
        val id = BoundSortField(sort("id", pivotValue = null), sortField(WhereClauseTable.id))

        val exception = assertFailsWith<InvalidCursorException> {
            componentsFor(boundPlan(id))
        }

        assertContains(exception.message.orEmpty(), "where_clause_table.id")
    }

    // endregion

    // region nullable field

    @Test
    fun `given a nullable field with non-null pivot, when built, then a single ValueComponent is passed`() {
        val score = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))

        val components = componentsFor(boundPlan(score))

        val fields = components.map { assertIs<ValueComponent<*>>(it).field }
        fields.assertHasOnlyBoundInOrder(score)
    }

    @Test
    fun `given a nullable field with null pivot, when built, then a single ValueComponent is passed`() {
        val score = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))

        val components = componentsFor(boundPlan(score))

        val fields = components.map { assertIs<ValueComponent<*>>(it).field }
        fields.assertHasOnlyBoundInOrder(score)
    }

    @Test
    fun `given a nullable field and NULLS_FIRST, when built, then its ValueComponent carries NULLS_FIRST`() {
        val score = BoundSortField(sort("score", pivotValue = "1.0"), sortField(WhereClauseTable.score))
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_FIRST }

        val components = componentsFor(boundPlan(score), config = config)

        val component = assertIs<ValueComponent<*>>(components.single())
        assertEquals(NullSortOrder.NULLS_FIRST, component.nullSortOrder)
    }

    @Test
    fun `given a nullable field and NULLS_LAST, when built, then its ValueComponent carries NULLS_LAST`() {
        val score = BoundSortField(sort("score", pivotValue = "1.0"), sortField(WhereClauseTable.score))
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }

        val components = componentsFor(boundPlan(score), config = config)

        val component = assertIs<ValueComponent<*>>(components.single())
        assertEquals(NullSortOrder.NULLS_LAST, component.nullSortOrder)
    }

    // endregion

    // region multiple fields

    @Test
    fun `given two non-nullable fields, when built, then one ValueComponent per field is passed in order`() {
        val name = BoundSortField(sort("name", SortDirection.ASC, pivotValue = "Delta"), sortField(WhereClauseTable.name))
        val id = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "7"), sortField(WhereClauseTable.id))

        val components = componentsFor(boundPlan(name, id))

        val fields = components.map { assertIs<ValueComponent<*>>(it).field }
        fields.assertHasOnlyBoundInOrder(name, id)
    }

    @Test
    fun `given a non-nullable then a nullable field with null pivot, when built, then one ValueComponent per field is passed in order`() {
        val id = BoundSortField(sort("id", pivotValue = "1"), sortField(WhereClauseTable.id))
        val score = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))

        val components = componentsFor(boundPlan(id, score))

        val fields = components.map { assertIs<ValueComponent<*>>(it).field }
        fields.assertHasOnlyBoundInOrder(id, score)
    }

    // endregion

    // region predicate mode

    @Test
    fun `given two fields in one direction and the FAST predicate mode, when built, then the predicate is led by a FastBound over both`() {
        val name = BoundSortField(sort("name", SortDirection.ASC, pivotValue = "Delta"), sortField(WhereClauseTable.name))
        val id = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "7"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val predicate = WhereClauseTable.id eq 99

        val conjunction = assertNotNull(conjunctionFor(boundPlan(name, id), predicate, config))

        val bounded = assertIs<FastBound>(conjunction.leading).plan.fields
        bounded.assertHasOnlyBoundInOrder(name, id)
        assertSame(predicate, conjunction.rest)
    }

    @Test
    fun `given a nullable first field with non-null pivot, NULLS_LAST and the FAST predicate mode, when built, then the predicate is returned without a bound`() {
        val score = BoundSortField(sort("score", SortDirection.ASC, pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val config = paginationConfig {
            predicateMode = PredicateMode.FAST
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val predicate = WhereClauseTable.id eq 99

        val result = resultFor(boundPlan(score), predicate, config)

        assertSame(predicate, result)
    }

    @Test
    fun `given a predicate builder that narrows nothing and the FAST predicate mode, when built, then no bound is added`() {
        val id = BoundSortField(sort("id", pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }

        val result = resultFor(boundPlan(id), predicate = null, config = config)

        assertNull(result)
    }

    @Test
    fun `given a non-nullable first field ascending and the NORMAL predicate mode, when built, then the predicate is returned without a bound`() {
        val id = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val predicate = WhereClauseTable.id eq 99

        val result = resultFor(boundPlan(id), predicate, config)

        assertSame(predicate, result)
    }

    @Test
    fun `given a non-nullable first field descending and the NORMAL predicate mode, when built, then the predicate is returned without a bound`() {
        val id = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val predicate = WhereClauseTable.id eq 99

        val result = resultFor(boundPlan(id), predicate, config)

        assertSame(predicate, result)
    }

    // endregion
}
