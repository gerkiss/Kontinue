package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.*
import io.github.gerkiss.kontinue.core.stubs.SortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldStub
import kotlin.test.Test
import kotlin.test.assertFailsWith

class SortFieldLookupResolverTest {

    private val resolver = DefaultSortFieldLookupResolver

    // region empty

    @Test
    fun `given empty normalizedSorts, when resolved, then all lists are empty`() {
        val registry = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "test_table"))

        val result = resolver.resolve(paginationConfig(), listOf(registry), emptyList())

        result.assertNormalizedIsEmpty()
        result.assertAppliedIsEmpty()
        result.assertIgnoredIsEmpty()
        result.assertResolvedIsEmpty()
    }

    // endregion

    // region unsupported field policy

    @Test
    fun `given unknown sort field and IGNORE policy, when resolved, then resolvedFields and appliedSorts are empty, ignoredSorts contains field`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }
        val registry = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "test_table"))
        val sort = SortSpec("unknown", SortDirection.ASC)

        val result = resolver.resolve(config, listOf(registry), listOf(sort))

        result.assertHasExactlyNormalized(sort)
        result.assertAppliedIsEmpty()
        result.assertHasExactlyIgnored(sort)
        result.assertResolvedIsEmpty()
    }

    @Test
    fun `given unknown sort field and ERROR policy, when resolved, then InvalidSortException is thrown`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }
        val registry = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "test_table"))
        val sort = SortSpec("unknown", SortDirection.ASC)

        assertFailsWith<InvalidSortException> {
            resolver.resolve(config, listOf(registry), listOf(sort))
        }
    }

    @Test
    fun `given mixed known and unknown sort fields with IGNORE policy, when resolved, then appliedSorts and ignoredSorts are correct`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }
        val registry = SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test_table"),
            sortFieldStub<String>(name = "name", table = "test_table")
        )
        val knownSort = SortSpec("id", SortDirection.ASC)
        val unknownSort = SortSpec("unknown", SortDirection.DESC)

        val result = resolver.resolve(config, listOf(registry), listOf(knownSort, unknownSort))

        result.assertHasExactlyNormalized(knownSort, unknownSort)
        result.assertHasExactlyApplied(knownSort)
        result.assertHasExactlyIgnored(unknownSort)
        result.assertHasExactlyResolved(knownSort to registry.fields[0])
    }

    // endregion

    // region registry lookup

    @Test
    fun `given known sort field in second registry, when resolved, then field is resolved`() {
        val registry1 = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "test_table"))
        val registry2 = SortFieldRegistry(sortFieldStub<String>(name = "name", table = "test_table"))
        val sort = SortSpec("name", SortDirection.ASC)

        val result = resolver.resolve(paginationConfig(), listOf(registry1, registry2), listOf(sort))

        result.assertHasExactlyApplied(sort)
        result.assertIgnoredIsEmpty()
        result.assertHasExactlyResolved(sort to registry2.fields[0])
    }

    @Test
    fun `given two registries with same field name and simple name sort, when resolved, then first registry field is used`() {
        val registry1 = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "test_table"))
        val registry2 = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "another_test_table"))
        val sort = SortSpec("id", SortDirection.ASC)

        val result = resolver.resolve(paginationConfig(), listOf(registry1, registry2), listOf(sort))

        result.assertHasExactlyApplied(sort)
        result.assertIgnoredIsEmpty()
        result.assertHasExactlyResolved(sort to registry1.fields[0])
    }

    @Test
    fun `given two registries with same field name and qualified name sort, when resolved, then correct registry field is used`() {
        val registry1 = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "test_table"))
        val registry2 = SortFieldRegistry(sortFieldStub<Int>(name = "id", table = "another_test_table"))
        val sort = SortSpec("another_test_table.id", SortDirection.ASC)

        val result = resolver.resolve(paginationConfig(), listOf(registry1, registry2), listOf(sort))

        result.assertHasExactlyApplied(sort)
        result.assertIgnoredIsEmpty()
        result.assertHasExactlyResolved(sort to registry2.fields[0])
    }

    @Test
    fun `given multiple known sort fields, when resolved, then all are resolved with correct field and mapper`() {
        val registry = SortFieldRegistry(
            sortFieldStub<Int>(name = "id", table = "test_table"),
            sortFieldStub<String>(name = "name", table = "test_table")
        )
        val sorts = listOf(
            SortSpec("id", SortDirection.ASC),
            SortSpec("name", SortDirection.DESC)
        )

        val result = resolver.resolve(paginationConfig(), listOf(registry), sorts)

        result.assertHasExactlyApplied(*sorts.toTypedArray())
        result.assertIgnoredIsEmpty()
        result.assertHasExactlyResolved(
            sorts[0] to registry.fields[0],
            sorts[1] to registry.fields[1]
        )
    }

    // endregion

    // region nullable field policy

    @Test
    fun `given nullable sort field and nullSortEnabled false, when resolved, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullSortEnabled = false }
        val registry = SortFieldRegistry(
            sortFieldStub<Double>(
                reference = SortFieldReferenceStub(isNullable = true),
                name = "score",
                table = "test_table"
            )
        )
        val sorts = listOf(SortSpec("score", SortDirection.ASC))

        assertFailsWith<InvalidSortException> {
            resolver.resolve(config, listOf(registry), sorts)
        }
    }

    @Test
    fun `given nullable sort field and nullSortEnabled true, when resolved, then field is resolved`() {
        val config = paginationConfig { nullSortEnabled = true }
        val registry = SortFieldRegistry(
            sortFieldStub<Double>(
                reference = SortFieldReferenceStub(isNullable = true),
                name = "score",
                table = "test_table"
            )
        )
        val sort = SortSpec("score", SortDirection.ASC)

        val result = resolver.resolve(config, listOf(registry), listOf(sort))

        result.assertHasExactlyApplied(sort)
        result.assertIgnoredIsEmpty()
        result.assertHasExactlyResolved(sort to registry.fields[0])
    }

    // endregion
}