package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.assertBoundSortField
import io.github.gerkiss.kontinue.core.helpers.boundPlan
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.exposed.helpers.assertNullFlagSpec
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.stubs.lexicographicPredicateBuilderStub
import io.github.gerkiss.kontinue.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greaterEq
import org.jetbrains.exposed.v1.core.intLiteral
import org.jetbrains.exposed.v1.core.lessEq
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull

private object WhereClauseTable : Table("where_clause_table") {
    val id = integer("id")
    val score = double("score").nullable()
}

class WhereClauseBuilderTest {

    /** The components the builder hands to the predicate builder for [plan]. */
    private fun componentsFor(
        plan: BoundSortPlan,
        config: PaginationConfig = paginationConfig(),
        nullFlagSpecBuilder: NullFlagSpecBuilder = nullFlagSpecBuilderStub()
    ): List<ExposedComponent> {
        var components: List<ExposedComponent>? = null
        val builder = DefaultWhereClauseBuilder(
            predicateBuilder = lexicographicPredicateBuilderStub {
                onBuild = {
                    components = it
                    Op.TRUE
                }
            },
            nullFlagSpecBuilder = nullFlagSpecBuilder
        )

        builder.build(config, plan)

        return assertNotNull(components, "The predicate builder was never called")
    }

    /** What the builder returns for [plan] when the predicate builder returns [predicate]. */
    private fun builtWith(
        plan: BoundSortPlan,
        predicate: Op<Boolean>?,
        config: PaginationConfig,
        nullFlagSpecBuilder: NullFlagSpecBuilder = nullFlagSpecBuilderStub()
    ): Op<Boolean>? = DefaultWhereClauseBuilder(
        predicateBuilder = lexicographicPredicateBuilderStub { onBuild = { predicate } },
        nullFlagSpecBuilder = nullFlagSpecBuilder
    ).build(config, plan)

    private fun nullFlagSpecBuilder(spec: NullFlagSpec) =
        nullFlagSpecBuilderStub { onBuild = { _, _, _ -> spec } }

    // region empty plan

    @Test
    fun `given no bound fields, when built, then empty component list is passed to predicate builder`() {
        val components = componentsFor(boundPlan())

        assertEquals(emptyList(), components)
    }

    // endregion

    // region non-nullable column

    @Test
    fun `given non-nullable column with non-null pivot, when built, then single ValueComponent is passed`() {
        val bound = BoundSortField(sort("id", pivotValue = "42"), sortField(WhereClauseTable.id))

        val components = componentsFor(boundPlan(bound))

        assertEquals(1, components.size)
        assertIs<ValueComponent<*>>(components[0])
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
    fun `given nullable column with non-null pivot, when built, then NullComponent followed by ValueComponent is passed`() {
        val bound = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        val components = componentsFor(boundPlan(bound), nullFlagSpecBuilder = nullFlagSpecBuilder)

        assertEquals(2, components.size)
        assertIs<NullComponent>(components[0])
        assertIs<ValueComponent<*>>(components[1])
    }

    @Test
    fun `given nullable column with null pivot, when built, then only NullComponent is passed`() {
        val bound = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        val components = componentsFor(boundPlan(bound), nullFlagSpecBuilder = nullFlagSpecBuilder)

        assertEquals(1, components.size)
        assertIs<NullComponent>(components[0])
    }

    // endregion

    // region multiple sorts

    @Test
    fun `given two non-nullable sorts, when built, then two ValueComponents are passed in order`() {
        val bound1 = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "2"), sortField(WhereClauseTable.id))

        val components = componentsFor(boundPlan(bound1, bound2))

        assertEquals(2, components.size)
        assertIs<ValueComponent<*>>(components[0])
        assertIs<ValueComponent<*>>(components[1])
    }

    @Test
    fun `given non-nullable then nullable sort with non-null pivot, when built, then ValueComponent then NullComponent+ValueComponent are passed`() {
        val bound1 = BoundSortField(sort("id", pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        val components = componentsFor(boundPlan(bound1, bound2), nullFlagSpecBuilder = nullFlagSpecBuilder)

        assertEquals(3, components.size)
        assertIs<ValueComponent<*>>(components[0])
        assertIs<NullComponent>(components[1])
        assertIs<ValueComponent<*>>(components[2])
    }

    @Test
    fun `given non-nullable then nullable sort with null pivot, when built, then ValueComponent then only NullComponent are passed`() {
        val bound1 = BoundSortField(sort("id", pivotValue = "1"), sortField(WhereClauseTable.id))
        val bound2 = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(1)))

        val components = componentsFor(boundPlan(bound1, bound2), nullFlagSpecBuilder = nullFlagSpecBuilder)

        assertEquals(2, components.size)
        assertIs<ValueComponent<*>>(components[0])
        assertIs<NullComponent>(components[1])
    }

    // endregion

    // region component contents

    @Test
    fun `given nullable column with non-null pivot, when built, then ValueComponent contains correct data`() {
        val bound = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        val components = componentsFor(boundPlan(bound), nullFlagSpecBuilder = nullFlagSpecBuilder)

        val valueComponent = assertIs<ValueComponent<*>>(components[1])
        assertBoundSortField(bound, valueComponent.field)
    }

    @Test
    fun `given nullable column with null pivot, when built, then NullComponent contains correct data`() {
        val bound = BoundSortField(sort("score", pivotValue = null), sortField(WhereClauseTable.score))
        val nullFlagSpec = NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0))

        val components = componentsFor(boundPlan(bound), nullFlagSpecBuilder = nullFlagSpecBuilder(nullFlagSpec))

        val nullComponent = assertIs<NullComponent>(components[0])
        assertNullFlagSpec(nullFlagSpec, nullComponent.spec)
    }

    @Test
    fun `given nullable column, when built, then nullFlagSpecBuilder is called with the configured null sort order and the decoded pivot`() {
        val config = paginationConfig { nullSortOrder = NullSortOrder.NULLS_LAST }
        var capturedSortOrder: NullSortOrder? = null
        var capturedPivotValue: Any? = "NOT_CAPTURED"
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, sortOrder, pivotValue ->
                capturedSortOrder = sortOrder
                capturedPivotValue = pivotValue
                NullFlagSpec(intLiteral(0), SortDirection.DESC, intLiteral(1))
            }
        }
        val bound = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "1.0"),
            field = sortField(WhereClauseTable.score)
        )

        componentsFor(boundPlan(bound), config = config, nullFlagSpecBuilder = nullFlagSpecBuilder)

        assertEquals(NullSortOrder.NULLS_LAST, capturedSortOrder)
        assertEquals(1.0, capturedPivotValue)
    }

    // endregion

    // region predicate mode

    @Test
    fun `given a non-nullable first sort ascending and the FAST predicate mode, when built, then the predicate is led by a greater-or-equal bound on it`() {
        val bound = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }

        withDatabaseContext {
            val predicate = WhereClauseTable.id eq 99
            val expected = (WhereClauseTable.id.greaterEq(42) and predicate).toString()

            val built = builtWith(boundPlan(bound), predicate, config)

            assertEquals(expected, built.toString())
        }
    }

    @Test
    fun `given a non-nullable first sort descending and the FAST predicate mode, when built, then the predicate is led by a less-or-equal bound on it`() {
        val bound = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }

        withDatabaseContext {
            val predicate = WhereClauseTable.id eq 99
            val expected = (WhereClauseTable.id.lessEq(42) and predicate).toString()

            val built = builtWith(boundPlan(bound), predicate, config)

            assertEquals(expected, built.toString())
        }
    }

    @Test
    fun `given two non-nullable sorts and the FAST predicate mode, when built, then only the first one gets a bound`() {
        val first = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "1"), sortField(WhereClauseTable.id))
        val second = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "2"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }

        withDatabaseContext {
            val predicate = WhereClauseTable.id eq 99
            val expected = (WhereClauseTable.id.greaterEq(1) and predicate).toString()

            val built = builtWith(boundPlan(first, second), predicate, config)

            assertEquals(expected, built.toString())
        }
    }

    @Test
    fun `given a nullable first sort and the FAST predicate mode, when built, then the predicate is returned without a bound`() {
        val bound = BoundSortField(sort("score", pivotValue = "3.14"), sortField(WhereClauseTable.score))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val nullFlagSpecBuilder = nullFlagSpecBuilder(NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)))

        withDatabaseContext {
            val predicate = WhereClauseTable.id eq 99

            val built = builtWith(boundPlan(bound), predicate, config, nullFlagSpecBuilder)

            assertEquals(predicate.toString(), built.toString())
        }
    }

    @Test
    fun `given a predicate builder that narrows nothing and the FAST predicate mode, when built, then no bound is added`() {
        val bound = BoundSortField(sort("id", pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.FAST }

        val built = builtWith(boundPlan(bound), predicate = null, config = config)

        assertNull(built)
    }

    @Test
    fun `given a non-nullable first sort ascending and the NORMAL predicate mode, when built, then the predicate is returned without a bound`() {
        val bound = BoundSortField(sort("id", SortDirection.ASC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }

        withDatabaseContext {
            val predicate = WhereClauseTable.id eq 99

            val built = builtWith(boundPlan(bound), predicate, config)

            assertEquals(predicate.toString(), built.toString())
        }
    }

    @Test
    fun `given a non-nullable first sort descending and the NORMAL predicate mode, when built, then the predicate is returned without a bound`() {
        val bound = BoundSortField(sort("id", SortDirection.DESC, pivotValue = "42"), sortField(WhereClauseTable.id))
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }

        withDatabaseContext {
            val predicate = WhereClauseTable.id eq 99

            val built = builtWith(boundPlan(bound), predicate, config)

            assertEquals(predicate.toString(), built.toString())
        }
    }

    // endregion
}
