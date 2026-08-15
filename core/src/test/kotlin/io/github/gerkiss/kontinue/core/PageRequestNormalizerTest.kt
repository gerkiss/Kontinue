package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.*
import io.github.gerkiss.kontinue.core.stubs.sortCursorCodecStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class PageRequestNormalizerTest {

    private fun testNormalizer(
        config: PaginationConfig = paginationConfig(),
        decodedCursor: SortCursor? = null
    ) = DefaultPageRequestNormalizer(
        config,
        sortCursorCodecStub { onDecode = { decodedCursor } }
    )

    private fun rawRequest(
        pageSize: String? = null,
        sorts: List<String> = emptyList(),
        cursor: String? = null
    ) = RawPageRequest(pageSize = pageSize, sorts = sorts, cursor = cursor)

    private fun sort(field: String, direction: SortDirection = SortDirection.ASC, pivotValue: String? = null) =
        SortSpec(field = field, direction = direction, pivotValue = pivotValue)

    private fun anchor(field: String, direction: SortDirection = SortDirection.ASC, value: String? = null) =
        SortCursorAnchor(field = field, direction = direction, value = value)

    // region Page size

    @Test
    fun `given null page size and no default configured, when normalized, then page size is zero`() {
        val config = paginationConfig { defaultPageSize = null }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(pageSize = null))

        assertEquals(0, result.pageSize)
    }

    @Test
    fun `given null page size and default configured, when normalized, then default page size is used`() {
        val config = paginationConfig { defaultPageSize = 20 }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(pageSize = null))

        assertEquals(20, result.pageSize)
    }

    @Test
    fun `given page size within limit, when normalized, then page size is used as is`() {
        val config = paginationConfig {
            defaultPageSize = null
            maxPageSize = 100
        }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(pageSize = "50"))

        assertEquals(50, result.pageSize)
    }

    @Test
    fun `given page size exceeds maximum, when normalized, then page size is capped at maximum`() {
        val config = paginationConfig {
            defaultPageSize = null
            maxPageSize = 50
        }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(pageSize = "200"))

        assertEquals(50, result.pageSize)
    }

    @Test
    fun `given non-numeric page size, when normalized, then throws`() {
        val normalizer = testNormalizer()

        assertFailsWith<InvalidPageSizeException> {
            normalizer.normalize(rawRequest(pageSize = "abc"))
        }
    }

    @Test
    fun `given negative page size, when normalized, then throws`() {
        val normalizer = testNormalizer()

        assertFailsWith<InvalidPageSizeException> {
            normalizer.normalize(rawRequest(pageSize = "-1"))
        }
    }

    // endregion

    // region Sort parsing

    @Test
    fun `given sort with explicit ascending direction, when normalized, then sort is parsed with ascending direction`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc")))

        result.assertHasNormalized(sort("name", SortDirection.ASC))
    }

    @Test
    fun `given sort with explicit descending direction, when normalized, then sort is parsed with descending direction`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,desc")))

        result.assertHasNormalized(sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sort with no direction, when normalized, then configured default direction is applied`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name")))

        result.assertHasNormalized(sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sort with invalid direction, when normalized, then throws`() {
        val normalizer = testNormalizer()

        assertFailsWith<InvalidSortException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,up")))
        }
    }

    @Test
    fun `given blank sort entry, when normalized, then entry is ignored`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("  ", "name,asc")))

        result.assertHasNormalized(sort("name", SortDirection.ASC))
        assertTrue(result.normalizedSorts.none { it.field.isBlank() })
    }

    @Test
    fun `given multiple sorts with different directions, when normalized, then each sort is parsed with correct field and direction in original order`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "title,desc", "score,asc")))

        result.assertNormalizedAt(0, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(1, sort("title", SortDirection.DESC))
        result.assertNormalizedAt(2, sort("score", SortDirection.ASC))
    }

    // endregion

    // region Duplicate sort policy

    @Test
    fun `given duplicate sort fields and error policy, when normalized, then throws`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.ERROR }
        val normalizer = testNormalizer(config = config)

        assertFailsWith<InvalidSortException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))
        }
    }

    @Test
    fun `given duplicate sort fields and first wins policy, when normalized, then first occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))

        result.assertHasNormalized(sort("name", SortDirection.ASC))
        assertEquals(1, result.normalizedSorts.count { it.field == "name" })
    }

    @Test
    fun `given duplicate sort fields and last wins policy, when normalized, then last occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.LAST_WINS }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))

        result.assertHasNormalized(sort("name", SortDirection.DESC))
        assertEquals(1, result.normalizedSorts.count { it.field == "name" })
    }

    @Test
    fun `given no duplicate sort fields, when normalized, then all sorts are kept regardless of policy`() {
        DuplicateSortPolicy.entries.forEach { policy ->
            val config = paginationConfig { duplicateSortPolicy = policy }
            val normalizer = testNormalizer(config = config)

            val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "title,desc", "score,asc")))

            result.assertHasNormalized(
                sort("name", SortDirection.ASC),
                sort("title", SortDirection.DESC),
                sort("score", SortDirection.ASC)
            )
        }
    }

    // endregion

    // region Tie-breaker normalization

    @Test
    fun `given no sorts, when normalized, then only tie-breaker is present`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.ASC
        }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = emptyList()))

        result.assertHasExactlyNormalized(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given sorts without tie-breaker, when normalized, then tie-breaker is appended at the end`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.DESC
        }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc")))

        result.assertNormalizedCount(2)
        result.assertNormalizedAt(0, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(1, sort("id", SortDirection.DESC))
    }

    @Test
    fun `given tie-breaker as last sort, when normalized, then sorts are unchanged`() {
        val config = paginationConfig { defaultTieBreakerField = "id" }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "id,asc")))

        result.assertNormalizedCount(2)
        result.assertNormalizedAt(0, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(1, sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker in the middle of sorts, when normalized, then sorts are truncated after tie-breaker`() {
        val config = paginationConfig { defaultTieBreakerField = "id" }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "id,asc", "title,asc")))

        result.assertNormalizedCount(2)
        result.assertNormalizedAt(0, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(1, sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker as only sort, when normalized, then only tie-breaker is present`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.DESC
        }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("id,asc")))

        result.assertHasExactlyNormalized(sort("id", SortDirection.ASC))
    }

    // endregion

    // region removedSorts / addedSorts

    @Test
    fun `given tie-breaker not in input sorts, when normalized, then tie-breaker appears in added sorts`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.DESC
        }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc")))

        result.assertHasExactlyAdded(sort("id", SortDirection.DESC))
        result.assertRemovedIsEmpty()
    }

    @Test
    fun `given tie-breaker in middle and trailing sorts exist, when normalized, then trailing sorts appear in removed sorts`() {
        val config = paginationConfig { defaultTieBreakerField = "id" }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "id,asc", "title,asc")))

        result.assertHasExactlyRemoved(sort("title", SortDirection.ASC))
        result.assertAddedIsEmpty()
    }

    @Test
    fun `given sorts unchanged after normalization, when normalized, then no sorts are added or removed`() {
        val config = paginationConfig { defaultTieBreakerField = "id" }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "id,asc")))

        result.assertAddedIsEmpty()
        result.assertRemovedIsEmpty()
    }

    // endregion

    // region Cursor

    @Test
    fun `given null cursor, when normalized, then no pivot values are applied`() {
        val config = paginationConfig { defaultTieBreakerField = "id" }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = null))

        assertTrue(result.normalizedSorts.all { it.pivotValue == null })
    }

    @Test
    fun `given blank cursor token, when normalized, then no pivot values are applied`() {
        val config = paginationConfig { defaultTieBreakerField = "id" }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "   "))

        assertTrue(result.normalizedSorts.all { it.pivotValue == null })
    }

    @Test
    fun `given valid cursor matching all sorts, when normalized, then pivot values are set on each sort`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.ASC
        }
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = "Alice"),
                anchor("id", SortDirection.ASC, value = "42")
            )
        )
        val normalizer = testNormalizer(config = config, decodedCursor = cursor)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))

        result.assertHasNormalized(
            sort("name", SortDirection.ASC, pivotValue = "Alice"),
            sort("id", SortDirection.ASC, pivotValue = "42")
        )
    }

    @Test
    fun `given cursor with null anchor value, when normalized, then null pivot value is set`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.ASC
        }
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = null),
                anchor("id", SortDirection.ASC, value = null)
            )
        )
        val normalizer = testNormalizer(config = config, decodedCursor = cursor)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))

        result.assertHasNormalized(
            sort("name", SortDirection.ASC, pivotValue = null),
            sort("id", SortDirection.ASC, pivotValue = null)
        )
    }

    @Test
    fun `given invalid cursor token, when normalized, then throws`() {
        val normalizer = testNormalizer(decodedCursor = null)

        assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "invalid"))
        }
    }

    @Test
    fun `given cursor with missing anchor for a sort field, when normalized, then throws`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.ASC
        }
        val cursor = SortCursor(
            anchors = listOf(
                anchor("id", SortDirection.ASC, value = "42")
            )
        )
        val normalizer = testNormalizer(config = config, decodedCursor = cursor)

        assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))
        }
    }

    @Test
    fun `given cursor with mismatched direction for a sort field, when normalized, then throws`() {
        val config = paginationConfig {
            defaultTieBreakerField = "id"
            defaultSortDirection = SortDirection.ASC
        }
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.DESC, value = "Alice"),
                anchor("id", SortDirection.ASC, value = "42")
            )
        )
        val normalizer = testNormalizer(config = config, decodedCursor = cursor)

        assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))
        }
    }

    // endregion
}