package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.PaginationConfig
import me.gkiss01.pagination.core.SortDirection
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.core.helpers.paginationConfig
import me.gkiss01.pagination.exposed.helpers.TestTable
import me.gkiss01.pagination.exposed.helpers.assertHasExactlyOrderBy
import me.gkiss01.pagination.exposed.helpers.assertOrderByAt
import me.gkiss01.pagination.exposed.helpers.assertOrderByCount
import me.gkiss01.pagination.exposed.stubs.columnValueMapperStub
import me.gkiss01.pagination.exposed.stubs.nullFlagSpecBuilderStub
import me.gkiss01.pagination.exposed.stubs.sortFieldResolverStub
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertEquals

class OrderBySpecBuilderTest {

    private fun <T : Comparable<T>> resolvedSort(
        sort: SortSpec,
        column: Column<T?>
    ): ResolvedSortSpec<T> = ResolvedSortSpec(sort = sort, column = column, mapper = columnValueMapperStub())

    // region resolver delegation

    @Test
    fun `when built, then resolver is called with correct config, registries and normalizedSorts`() {
        var capturedConfig: PaginationConfig? = null
        var capturedRegistries: List<SortFieldRegistry>? = null
        var capturedSorts: List<SortSpec>? = null
        val sortFieldResolver = sortFieldResolverStub {
            onResolve = { config, registries, sorts ->
                capturedConfig = config
                capturedRegistries = registries
                capturedSorts = sorts
                SortFieldResolution(sorts, emptyList())
            }
        }
        val config = paginationConfig { nullSortEnabled = true }
        val registry = SortFieldRegistry(sortField(TestTable.id))
        val sort = SortSpec("id", SortDirection.ASC)
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub(),
            sortFieldResolver = sortFieldResolver
        )

        builder.build(config, listOf(registry), listOf(sort))

        assertEquals(config, capturedConfig)
        assertEquals(listOf(registry), capturedRegistries)
        assertEquals(listOf(sort), capturedSorts)
    }

    @Test
    fun `when built, then fieldResolution contains the resolution returned by the resolver`() {
        val sort = SortSpec("unknown", SortDirection.ASC)
        val sortFieldResolver = sortFieldResolverStub {
            onResolve = { _, _, sorts -> SortFieldResolution(sorts, emptyList()) }
        }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub(),
            sortFieldResolver = sortFieldResolver
        )

        val result = builder.build(paginationConfig(), emptyList(), listOf(sort))

        val expected = SortFieldResolution(listOf(sort), emptyList())
        assertEquals(expected, result.fieldResolution)
    }

    // endregion

    // region orderBy expressions

    @Test
    fun `given non-nullable resolved sort, when built, then orderBy has one column entry`() {
        val sort = SortSpec("id", SortDirection.DESC)
        val resolvedSort = resolvedSort(sort, TestTable.id.asComparableColumn())
        val sortFieldResolver = sortFieldResolverStub {
            onResolve = { _, _, sorts -> SortFieldResolution(sorts, listOf(resolvedSort)) }
        }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub(),
            sortFieldResolver = sortFieldResolver
        )

        val result = builder.build(paginationConfig(), emptyList(), listOf(sort))

        result.assertHasExactlyOrderBy(TestTable.id to SortOrder.DESC)
    }

    @Test
    fun `given non-nullable resolved sort, when built, then nullFlagSpecBuilder is never called`() {
        val nullFlagSpecBuilderStub = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> error("NullFlagSpecBuilder.build should not be called for non-nullable column") }
        }
        val sort = SortSpec("id", SortDirection.ASC)
        val resolvedSort = resolvedSort(sort, TestTable.id.asComparableColumn())
        val sortFieldResolver = sortFieldResolverStub {
            onResolve = { _, _, sorts -> SortFieldResolution(sorts, listOf(resolvedSort)) }
        }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub,
            sortFieldResolver = sortFieldResolver
        )

        val result = builder.build(paginationConfig(), emptyList(), listOf(sort))

        result.assertHasExactlyOrderBy(TestTable.id to SortOrder.ASC)
    }

    @Test
    fun `given nullable resolved sort with nullSortEnabled true, when built, then orderBy has null flag entry before the column entry`() {
        val nullFlagExpression = intLiteral(99)
        val nullFlagSpecBuilderStub = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ ->
                NullFlagSpec(
                    expression = nullFlagExpression,
                    direction = SortDirection.ASC,
                    pivotExpression = intLiteral(0)
                )
            }
        }
        val sortName = SortSpec("name", SortDirection.DESC)
        val sortScore = SortSpec("score", SortDirection.ASC)
        val resolvedName = resolvedSort(sortName, TestTable.name.asComparableColumn())
        val resolvedScore = resolvedSort(sortScore, TestTable.score)
        val sortFieldResolver = sortFieldResolverStub {
            onResolve = { _, _, sorts -> SortFieldResolution(sorts, listOf(resolvedName, resolvedScore)) }
        }
        val config = paginationConfig { nullSortEnabled = true }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub,
            sortFieldResolver = sortFieldResolver
        )

        val result = builder.build(config, emptyList(), listOf(sortName, sortScore))

        result.assertOrderByCount(3)
        result.assertOrderByAt(0, TestTable.name, SortOrder.DESC)
        result.assertOrderByAt(1, nullFlagExpression, SortOrder.ASC)
        result.assertOrderByAt(2, TestTable.score, SortOrder.ASC)
    }

    // endregion
}