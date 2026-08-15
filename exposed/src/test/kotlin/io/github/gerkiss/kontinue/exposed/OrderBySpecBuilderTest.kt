package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.stubs.sortFieldLookupResolverStub
import io.github.gerkiss.kontinue.exposed.helpers.TestTable
import io.github.gerkiss.kontinue.exposed.helpers.assertHasExactlyOrderBy
import io.github.gerkiss.kontinue.exposed.helpers.assertOrderByAt
import io.github.gerkiss.kontinue.exposed.helpers.assertOrderByCount
import io.github.gerkiss.kontinue.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertEquals

class OrderBySpecBuilderTest {

    // region lookup resolver delegation

    @Test
    fun `given config, registries and sorts, when built, then lookup resolver is called with those exact values`() {
        var capturedConfig: PaginationConfig? = null
        var capturedRegistries: List<SortFieldRegistry>? = null
        var capturedSorts: List<SortSpec>? = null
        val sortFieldLookupResolver = sortFieldLookupResolverStub {
            onResolve = { config, registries, sorts ->
                capturedConfig = config
                capturedRegistries = registries
                capturedSorts = sorts
                SortFieldLookup(sorts, emptyList())
            }
        }
        val config = paginationConfig { nullSortEnabled = true }
        val registry = SortFieldRegistry(sortField(TestTable.id))
        val sort = SortSpec("id", SortDirection.ASC)
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub(),
            sortFieldLookupResolver = sortFieldLookupResolver
        )

        builder.build(config, listOf(registry), listOf(sort))

        assertEquals(config, capturedConfig)
        assertEquals(listOf(registry), capturedRegistries)
        assertEquals(listOf(sort), capturedSorts)
    }

    @Test
    fun `given lookup resolver returning a specific lookup, when built, then result contains that lookup`() {
        val sort = SortSpec("unknown", SortDirection.ASC)
        val sortFieldLookupResolver = sortFieldLookupResolverStub {
            onResolve = { _, _, sorts -> SortFieldLookup(sorts, emptyList()) }
        }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub(),
            sortFieldLookupResolver = sortFieldLookupResolver
        )

        val result = builder.build(paginationConfig(), emptyList(), listOf(sort))

        val expected = SortFieldLookup(listOf(sort), emptyList())
        assertEquals(expected, result.lookup)
    }

    // endregion

    // region orderBy expressions

    @Test
    fun `given non-nullable resolved field, when built, then orderBy has one column entry`() {
        val sort = SortSpec("id", SortDirection.DESC)
        val resolved = ResolvedSortField(sort = sort, field = sortField(TestTable.id))
        val sortFieldLookupResolver = sortFieldLookupResolverStub {
            onResolve = { _, _, sorts -> SortFieldLookup(sorts, listOf(resolved)) }
        }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub(),
            sortFieldLookupResolver = sortFieldLookupResolver
        )

        val result = builder.build(paginationConfig(), emptyList(), listOf(sort))

        result.assertHasExactlyOrderBy(TestTable.id to SortOrder.DESC)
    }

    @Test
    fun `given non-nullable resolved field, when built, then nullFlagSpecBuilder is never called`() {
        val nullFlagSpecBuilderStub = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ -> error("NullFlagSpecBuilder.build should not be called for non-nullable column") }
        }
        val sort = SortSpec("id", SortDirection.ASC)
        val resolved = ResolvedSortField(sort = sort, field = sortField(TestTable.id))
        val sortFieldLookupResolver = sortFieldLookupResolverStub {
            onResolve = { _, _, sorts -> SortFieldLookup(sorts, listOf(resolved)) }
        }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub,
            sortFieldLookupResolver = sortFieldLookupResolver
        )

        val result = builder.build(paginationConfig(), emptyList(), listOf(sort))

        result.assertHasExactlyOrderBy(TestTable.id to SortOrder.ASC)
    }

    @Test
    fun `given non-nullable and nullable resolved fields with nullSortEnabled true, when built, then nullable field gets a null flag entry before its column entry`() {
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
        val resolvedName = ResolvedSortField(sort = sortName, field = sortField(TestTable.name))
        val resolvedScore = ResolvedSortField(sort = sortScore, field = sortField(TestTable.score))
        val sortFieldLookupResolver = sortFieldLookupResolverStub {
            onResolve = { _, _, sorts -> SortFieldLookup(sorts, listOf(resolvedName, resolvedScore)) }
        }
        val config = paginationConfig { nullSortEnabled = true }
        val builder = DefaultOrderBySpecBuilder(
            nullFlagSpecBuilder = nullFlagSpecBuilderStub,
            sortFieldLookupResolver = sortFieldLookupResolver
        )

        val result = builder.build(config, emptyList(), listOf(sortName, sortScore))

        result.assertOrderByCount(3)
        result.assertOrderByAt(0, TestTable.name, SortOrder.DESC)
        result.assertOrderByAt(1, nullFlagExpression, SortOrder.ASC)
        result.assertOrderByAt(2, TestTable.score, SortOrder.ASC)
    }

    // endregion
}