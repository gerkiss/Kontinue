package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidSortException
import me.gkiss01.pagination.core.SortDirection
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.core.UnsupportedSortFieldPolicy
import me.gkiss01.pagination.core.helpers.paginationConfig
import me.gkiss01.pagination.exposed.helpers.*
import me.gkiss01.pagination.exposed.stubs.columnValueMapperStub
import me.gkiss01.pagination.exposed.stubs.nullFlagSpecBuilderStub
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.intLiteral
import kotlin.test.Test
import kotlin.test.assertFailsWith

class OrderBySpecBuilderTest {

    // region sort resolution - applied, ignored

    @Test
    fun `given unknown sort field and IGNORE policy, when built, then field is in ignoredSorts`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub())
        val registry = SortFieldRegistry(sortField(TestTable.id))
        val sorts = listOf(SortSpec("unknown", SortDirection.ASC))

        val result = builder.build(config, listOf(registry), sorts)

        result.assertHasExactlyNormalized(*sorts.toTypedArray())
        result.assertAppliedIsEmpty()
        result.assertHasExactlyIgnored(*sorts.toTypedArray())
        result.assertResolvedIsEmpty()
    }

    @Test
    fun `given unknown sort field and ERROR policy, when built, then InvalidSortException is thrown`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub())
        val registry = SortFieldRegistry(sortField(TestTable.id))
        val sorts = listOf(SortSpec("unknown", SortDirection.ASC))

        assertFailsWith<InvalidSortException> {
            builder.build(config, listOf(registry), sorts)
        }
    }

    @Test
    fun `given mixed known and unknown sort fields with IGNORE policy, when built, then appliedSorts and ignoredSorts are correct`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub())
        val registry = SortFieldRegistry(
            sortField(TestTable.id),
            sortField(TestTable.name)
        )
        val knownSort = SortSpec("id", SortDirection.ASC)
        val unknownSort = SortSpec("unknown", SortDirection.DESC)
        val sorts = listOf(knownSort, unknownSort)

        val result = builder.build(config, listOf(registry), sorts)

        result.assertHasExactlyNormalized(knownSort, unknownSort)
        result.assertHasExactlyApplied(knownSort)
        result.assertHasExactlyIgnored(unknownSort)
    }

    @Test
    fun `given known sort field in second registry, when built, then field is in appliedSorts`() {
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub())
        val registry1 = SortFieldRegistry(sortField(TestTable.id))
        val registry2 = SortFieldRegistry(sortField(TestTable.name))
        val sorts = listOf(SortSpec("name", SortDirection.ASC))

        val result = builder.build(paginationConfig(), listOf(registry1, registry2), sorts)

        result.assertHasExactlyNormalized(*sorts.toTypedArray())
        result.assertHasExactlyApplied(*sorts.toTypedArray())
        result.assertIgnoredIsEmpty()
    }

    // endregion

    // region sort resolution - resolved

    @Test
    fun `given multiple known sort fields, when built, then resolvedSorts is correct`() {
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub())
        val registry = SortFieldRegistry(
            sortField(TestTable.id),
            sortField(TestTable.name, mapper = columnValueMapperStub())
        )
        val sorts = listOf(
            SortSpec("id", SortDirection.ASC),
            SortSpec("name", SortDirection.DESC)
        )

        val result = builder.build(paginationConfig(), listOf(registry), sorts)

        result.assertHasExactlyResolved(
            sorts[0] to registry.fields[0],
            sorts[1] to registry.fields[1]
        )
    }

    // endregion

    // region null sort

    @Test
    fun `given nullable column and nullSortEnabled false, when built, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullSortEnabled = false }
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub())
        val registry = SortFieldRegistry(sortField(TestTable.score))
        val sorts = listOf(SortSpec("score", SortDirection.ASC))

        assertFailsWith<InvalidSortException> {
            builder.build(config, listOf(registry), sorts)
        }
    }

    @Test
    fun `given nullable column and nullSortEnabled true, when built, then field is in appliedSorts`() {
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
        val config = paginationConfig { nullSortEnabled = true }
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub)
        val registry = SortFieldRegistry(sortField(TestTable.score))
        val sorts = listOf(SortSpec("score", SortDirection.ASC))

        val result = builder.build(config, listOf(registry), sorts)

        result.assertHasExactlyApplied(*sorts.toTypedArray())
        result.assertIgnoredIsEmpty()
    }

    // endregion

    // region orderBy expressions

    @Test
    fun `given non-nullable column, when built, then orderBy has one column entry`() {
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub())
        val registry = SortFieldRegistry(sortField(TestTable.id))
        val sorts = listOf(SortSpec("id", SortDirection.DESC))

        val result = builder.build(paginationConfig(), listOf(registry), sorts)

        result.assertHasExactlyOrderBy(TestTable.id to SortOrder.DESC)
    }

    @Test
    fun `given non-nullable column, when built, then nullFlagSpecBuilder is never called`() {
        val nullFlagSpecBuilderStub = nullFlagSpecBuilderStub {
            onBuild = { _, _, _ ->
                error("NullFlagSpecBuilder.build should not be called for non-nullable column")
            }
        }
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub)
        val registry = SortFieldRegistry(sortField(TestTable.id))
        val sorts = listOf(SortSpec("id", SortDirection.ASC))

        val result = builder.build(paginationConfig(), listOf(registry), sorts)

        result.assertHasExactlyOrderBy(TestTable.id to SortOrder.ASC)
    }

    @Test
    fun `given nullable column with nullSortEnabled, when built, then orderBy has null flag entry before the column entry`() {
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
        val config = paginationConfig { nullSortEnabled = true }
        val builder = DefaultOrderBySpecBuilder(nullFlagSpecBuilderStub)
        val registry = SortFieldRegistry(
            sortField(TestTable.name),
            sortField(TestTable.score)
        )
        val sorts = listOf(
            SortSpec("name", SortDirection.DESC),
            SortSpec("score", SortDirection.ASC)
        )

        val result = builder.build(config, listOf(registry), sorts)

        result.assertOrderByCount(3)
        result.assertOrderByAt(0, TestTable.name, SortOrder.DESC)
        result.assertOrderByAt(1, nullFlagExpression, SortOrder.ASC)
        result.assertOrderByAt(2, TestTable.score, SortOrder.ASC)
    }

    // endregion
}
