package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.stubs.columnValueMapperStub
import io.github.gerkiss.kontinue.exposed.stubs.lexicographicPredicateBuilderStub
import io.github.gerkiss.kontinue.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs

class WhereClauseSpecBuilderTest {

    private fun builder(
        lexicographicPredicateBuilder: LexicographicPredicateBuilder = lexicographicPredicateBuilderStub()
    ) = DefaultWhereClauseSpecBuilder(lexicographicPredicateBuilder)

    private fun orderBySpec(
        vararg resolvedFields: ResolvedSortField<*>,
        nullFlagSpecBuilder: NullFlagSpecBuilder = nullFlagSpecBuilderStub()
    ) = OrderBySpec(
        lookup = SortFieldLookup(
            normalizedSorts = resolvedFields.map { it.sort },
            resolvedFields = resolvedFields.toList()
        ),
        orderBy = emptyList(),
        nullFlagSpecBuilder = nullFlagSpecBuilder
    )

    // region empty resolvedFields

    @Test
    fun `given no resolved fields, when built, then empty component list is passed to predicate builder`() {
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }

        builder(lexicographicPredicateBuilder).build(paginationConfig(), orderBySpec())

        assertEquals(emptyList(), capturedComponents)
    }

    // endregion

    // region non-nullable column

    @Test
    fun `given non-nullable column with non-null pivot, when built, then single ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = false }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val resolved = ResolvedSortField(
            sort = SortSpec("id", SortDirection.ASC, "42"),
            field = sortField(TestTable.id, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 42 } })
        )

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(resolved))

        assertEquals(1, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
    }

    @Test
    fun `given non-nullable column with null pivot, when built, then throws InvalidCursorException`() {
        val config = paginationConfig { nullSortEnabled = false }
        val resolved = ResolvedSortField(
            sort = SortSpec("id", SortDirection.ASC, null),
            field = sortField(TestTable.id, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )

        assertFailsWith<InvalidCursorException> {
            builder().build(config, orderBySpec(resolved))
        }
    }

    // endregion

    // region nullable column with nullSortEnabled = false

    @Test
    fun `given nullSortEnabled false and nullable column with non-null pivot, when built, then single ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = false }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val resolved = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, "3.14"),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(resolved))

        assertEquals(1, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
    }

    // endregion

    // region nullable column with nullSortEnabled = true

    @Test
    fun `given nullSortEnabled true and nullable column with non-null pivot, when built, then NullComponent followed by ValueComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val resolved = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, "3.14"),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )

        builder(lexicographicPredicateBuilder).build(
            config,
            orderBySpec(resolved, nullFlagSpecBuilder = nullFlagSpecBuilder)
        )

        assertEquals(2, capturedComponents.size)
        assertIs<NullComponent>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given nullSortEnabled true and nullable column with null pivot, when built, then only NullComponent is passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val resolved = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, null),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )

        builder(lexicographicPredicateBuilder).build(
            config,
            orderBySpec(resolved, nullFlagSpecBuilder = nullFlagSpecBuilder)
        )

        assertEquals(1, capturedComponents.size)
        assertIs<NullComponent>(capturedComponents[0])
    }

    // endregion

    // region multiple sorts

    @Test
    fun `given two non-nullable sorts, when built, then two ValueComponents are passed in order`() {
        val config = paginationConfig { nullSortEnabled = false }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val resolved1 = ResolvedSortField(
            sort = SortSpec("id", SortDirection.ASC, "1"),
            field = sortField(TestTable.id, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1 } })
        )
        val resolved2 = ResolvedSortField(
            sort = SortSpec("id", SortDirection.DESC, "2"),
            field = sortField(TestTable.id, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 2 } })
        )

        builder(lexicographicPredicateBuilder).build(config, orderBySpec(resolved1, resolved2))

        assertEquals(2, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<ValueComponent<*>>(capturedComponents[1])
    }

    @Test
    fun `given non-nullable then nullable sort with non-null pivot, when built, then ValueComponent then NullComponent+ValueComponent are passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val resolved1 = ResolvedSortField(
            sort = SortSpec("id", SortDirection.ASC, "1"),
            field = sortField(TestTable.id, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1 } })
        )
        val resolved2 = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, "3.14"),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )

        builder(lexicographicPredicateBuilder).build(
            config,
            orderBySpec(resolved1, resolved2, nullFlagSpecBuilder = nullFlagSpecBuilder)
        )

        assertEquals(3, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<NullComponent>(capturedComponents[1])
        assertIs<ValueComponent<*>>(capturedComponents[2])
    }

    @Test
    fun `given non-nullable then nullable sort with null pivot, when built, then ValueComponent then only NullComponent are passed`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(1)) }
        }
        val resolved1 = ResolvedSortField(
            sort = SortSpec("id", SortDirection.ASC, "1"),
            field = sortField(TestTable.id, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1 } })
        )
        val resolved2 = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, null),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )

        builder(lexicographicPredicateBuilder).build(
            config,
            orderBySpec(resolved1, resolved2, nullFlagSpecBuilder = nullFlagSpecBuilder)
        )

        assertEquals(2, capturedComponents.size)
        assertIs<ValueComponent<*>>(capturedComponents[0])
        assertIs<NullComponent>(capturedComponents[1])
    }

    // endregion

    // region component contents

    @Test
    fun `given nullable column with non-null pivot, when built, then ValueComponent contains correct data`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0)) }
        }
        val resolved = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, "3.14"),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 3.14 } })
        )

        builder(lexicographicPredicateBuilder).build(
            config,
            orderBySpec(resolved, nullFlagSpecBuilder = nullFlagSpecBuilder)
        )

        assertIs<ValueComponent<*>>(capturedComponents[1])
        val valueComponent = capturedComponents[1] as ValueComponent<*>
        assertEquals(resolved, valueComponent.field)
    }

    @Test
    fun `given nullable column with null pivot, when built, then NullComponent contains correct data`() {
        val config = paginationConfig { nullSortEnabled = true }
        lateinit var capturedComponents: List<ComparableComponent>
        val lexicographicPredicateBuilder =
            lexicographicPredicateBuilderStub { onBuild = { capturedComponents = it; Op.TRUE } }
        val nullFlagSpec = NullFlagSpec(intLiteral(1), SortDirection.ASC, intLiteral(0))
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> nullFlagSpec }
        }
        val resolved = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, null),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> null } })
        )

        builder(lexicographicPredicateBuilder).build(
            config,
            orderBySpec(resolved, nullFlagSpecBuilder = nullFlagSpecBuilder)
        )

        assertIs<NullComponent>(capturedComponents[0])
        val nullComponent = capturedComponents[0] as NullComponent
        assertEquals(nullFlagSpec, nullComponent.spec)
    }

    @Test
    fun `given nullable column, when built, then nullFlagSpecBuilder is called with correct arguments`() {
        val config = paginationConfig {
            nullSortEnabled = true
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val lexicographicPredicateBuilder = lexicographicPredicateBuilderStub { onBuild = { Op.TRUE } }
        var capturedSortOrder: NullSortOrder? = null
        var capturedPivotValue: Any? = "NOT_SET"
        val nullFlagSpecBuilder = nullFlagSpecBuilderStub {
            onBuild = { _, sortOrder, pivotValue ->
                capturedSortOrder = sortOrder
                capturedPivotValue = pivotValue
                NullFlagSpec(intLiteral(0), SortDirection.DESC, intLiteral(1))
            }
        }
        val resolved = ResolvedSortField(
            sort = SortSpec("score", SortDirection.ASC, "1.0"),
            field = sortField(TestTable.score, mapper = columnValueMapperStub { onValueFromString = { _, _ -> 1.0 } })
        )

        builder(lexicographicPredicateBuilder).build(
            config,
            orderBySpec(resolved, nullFlagSpecBuilder = nullFlagSpecBuilder)
        )

        assertEquals(NullSortOrder.NULLS_LAST, capturedSortOrder)
        assertEquals(1.0, capturedPivotValue)
    }

    // endregion
}