package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertHasExactlySort
import io.github.gerkiss.kontinue.core.helpers.assertHasSort
import io.github.gerkiss.kontinue.core.helpers.assertSortAt
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
import kotlin.test.*

class PageRequestNormalizerTest {

    private fun testNormalizer(
        config: PaginationConfig = paginationConfig(),
        decodedCursor: SortCursor? = null
    ) = DefaultPageRequestNormalizer(
        config,
        sortCursorSerializerStub { onDeserialize = { decodedCursor } }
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
    fun `given null page size and no default configured, when normalized, then the maximum page size is used`() {
        val config = paginationConfig {
            defaultPageSize = null
            maxPageSize = 40
        }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(pageSize = null))

        assertEquals(40, result.pageSize)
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
    fun `given page size of zero and the ERROR policy, when normalized, then throws`() {
        val config = paginationConfig { unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ERROR }
        val normalizer = testNormalizer(config = config)

        assertFailsWith<InvalidPageSizeException> {
            normalizer.normalize(rawRequest(pageSize = "0"))
        }
    }

    @Test
    fun `given page size of zero and the ALLOW policy, when normalized, then page size is zero`() {
        val config = paginationConfig { unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ALLOW }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(pageSize = "0"))

        assertEquals(0, result.pageSize)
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

        result.assertHasSort(sort("name", SortDirection.ASC))
    }

    @Test
    fun `given sort with explicit descending direction, when normalized, then sort is parsed with descending direction`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,desc")))

        result.assertHasSort(sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sort directions that differ only in case, when normalized, then each is parsed as the same direction`() {
        val normalizer = testNormalizer()

        val upper = normalizer.normalize(rawRequest(sorts = listOf("name,DESC")))
        val mixed = normalizer.normalize(rawRequest(sorts = listOf("name,DeSc")))

        upper.assertHasSort(sort("name", SortDirection.DESC))
        mixed.assertHasSort(sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sort with no direction, when normalized, then configured default direction is applied`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name")))

        result.assertHasSort(sort("name", SortDirection.DESC))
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

        result.assertHasSort(sort("name", SortDirection.ASC))
        assertTrue(result.sorts.none { it.field.isBlank() })
    }

    @Test
    fun `given sort with empty field name, when normalized, then throws instead of reading the direction as a field`() {
        val normalizer = testNormalizer()

        val exception = assertFailsWith<InvalidSortException> {
            normalizer.normalize(rawRequest(sorts = listOf(",asc")))
        }

        assertTrue(
            exception.message.orEmpty().contains(",asc"),
            "Expected the message to quote the offending token, got: '${exception.message}'"
        )
    }

    @Test
    fun `given sort with blank field name and a direction, when normalized, then throws`() {
        val normalizer = testNormalizer()

        assertFailsWith<InvalidSortException> {
            normalizer.normalize(rawRequest(sorts = listOf("  ,desc")))
        }
    }

    @Test
    fun `given sort with more parts than field and direction, when normalized, then throws`() {
        val normalizer = testNormalizer()

        assertFailsWith<InvalidSortException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc,desc")))
        }
    }

    @Test
    fun `given sort with a separator but no direction, when normalized, then throws`() {
        val normalizer = testNormalizer()

        assertFailsWith<InvalidSortException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,")))
        }
    }

    @Test
    fun `given multiple sorts with different directions, when normalized, then each sort is parsed with correct field and direction in original order`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "title,desc", "score,asc")))

        result.assertSortAt(0, sort("name", SortDirection.ASC))
        result.assertSortAt(1, sort("title", SortDirection.DESC))
        result.assertSortAt(2, sort("score", SortDirection.ASC))
    }

    // endregion

    // region Duplicate sort policy

    @Test
    fun `given duplicate sort fields and the ERROR policy, when normalized, then throws`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.ERROR }
        val normalizer = testNormalizer(config = config)

        assertFailsWith<InvalidSortException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))
        }
    }

    @Test
    fun `given duplicate sort fields and the FIRST_WINS policy, when normalized, then first occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))

        result.assertHasSort(sort("name", SortDirection.ASC))
        assertEquals(1, result.sorts.count { it.field == "name" })
    }

    @Test
    fun `given duplicate sort fields and the FIRST_WINS policy, when normalized, then the later occurrence is reported as a duplicate`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))

        assertEquals(listOf(sort("name", SortDirection.DESC)), result.duplicateSorts)
    }

    @Test
    fun `given duplicate sort fields and the LAST_WINS policy, when normalized, then last occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.LAST_WINS }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))

        result.assertHasSort(sort("name", SortDirection.DESC))
        assertEquals(1, result.sorts.count { it.field == "name" })
    }

    @Test
    fun `given duplicate sort fields and the LAST_WINS policy, when normalized, then the earlier occurrence is reported as a duplicate`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.LAST_WINS }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,desc")))

        assertEquals(listOf(sort("name", SortDirection.ASC)), result.duplicateSorts)
    }

    @Test
    fun `given no duplicate sort fields, when normalized, then all sorts are kept regardless of policy`() {
        DuplicateSortPolicy.entries.forEach { policy ->
            val config = paginationConfig { duplicateSortPolicy = policy }
            val normalizer = testNormalizer(config = config)

            val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "title,desc", "score,asc")))

            result.assertHasSort(
                sort("name", SortDirection.ASC),
                sort("title", SortDirection.DESC),
                sort("score", SortDirection.ASC)
            )
        }
    }

    @Test
    fun `given no duplicate sort fields, when normalized, then no sorts are reported as duplicates`() {
        DuplicateSortPolicy.entries.forEach { policy ->
            val config = paginationConfig { duplicateSortPolicy = policy }
            val normalizer = testNormalizer(config = config)

            val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "title,desc")))

            assertEquals(emptyList(), result.duplicateSorts)
        }
    }

    @Test
    fun `given the very same sort twice, when normalized, then a single occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc", "name,asc")))

        result.assertHasExactlySort(sort("name", SortDirection.ASC))
    }

    // endregion

    // region Cursor

    @Test
    fun `given null cursor, when normalized, then cursor is null`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = null))

        assertNull(result.cursor)
    }

    @Test
    fun `given blank cursor token, when normalized, then cursor is null`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "   "))

        assertNull(result.cursor)
    }

    @Test
    fun `given decodable cursor token, when normalized, then decoded cursor is carried through`() {
        val cursor = SortCursor(anchors = listOf(anchor("name", SortDirection.ASC, value = "Alice")))
        val normalizer = testNormalizer(decodedCursor = cursor)

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))

        assertEquals(cursor, result.cursor)
    }

    @Test
    fun `given invalid cursor token, when normalized, then throws`() {
        val normalizer = testNormalizer(decodedCursor = null)

        assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "invalid"))
        }
    }

    @Test
    fun `given cursor with configured version, when normalized, then decoded cursor is carried through`() {
        val cursor = SortCursor(version = 3, anchors = listOf(anchor("name", SortDirection.ASC, value = "Alice")))
        val normalizer = testNormalizer(
            config = paginationConfig { cursorVersion = 3 },
            decodedCursor = cursor
        )

        val result = normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))

        assertEquals(cursor, result.cursor)
    }

    @Test
    fun `given cursor from an older version, when normalized, then throws`() {
        val cursor = SortCursor(version = 1, anchors = listOf(anchor("name", SortDirection.ASC, value = "Alice")))
        val normalizer = testNormalizer(
            config = paginationConfig { cursorVersion = 2 },
            decodedCursor = cursor
        )

        val exception = assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))
        }

        assertEquals("Cursor version 1 is no longer supported, expected 2", exception.message)
    }

    @Test
    fun `given cursor from an unknown newer version, when normalized, then throws`() {
        val cursor = SortCursor(version = 9, anchors = listOf(anchor("name", SortDirection.ASC, value = "Alice")))
        val normalizer = testNormalizer(decodedCursor = cursor)

        assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(sorts = listOf("name,asc"), cursor = "token"))
        }
    }

    // endregion
}