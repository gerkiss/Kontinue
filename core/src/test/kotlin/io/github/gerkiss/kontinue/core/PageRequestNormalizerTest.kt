package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.rawRequest
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.core.helpers.sortCursor
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
import io.github.gerkiss.kontinue.core.stubs.sortParserStub
import kotlin.test.*

class PageRequestNormalizerTest {

    private fun testNormalizer(
        config: PaginationConfig = paginationConfig(),
        decodedCursor: SortCursor? = null,
        sortParser: SortParser = DefaultSortParser,
        cursorSerializer: SortCursorSerializer = sortCursorSerializerStub { onDeserialize = { decodedCursor } }
    ) = PageRequestNormalizer(
        config = config,
        sortParser = sortParser,
        cursorSerializer = cursorSerializer
    )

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
    fun `given non-numeric page size, when normalized, then InvalidPageSizeException is thrown`() {
        val normalizer = testNormalizer()

        val exception = assertFailsWith<InvalidPageSizeException> {
            normalizer.normalize(rawRequest(pageSize = "abc"))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "pageSize")
        assertContains(message, "abc")
    }

    @Test
    fun `given page size of zero and the ERROR policy, when normalized, then InvalidPageSizeException is thrown`() {
        val config = paginationConfig { unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ERROR }
        val normalizer = testNormalizer(config = config)

        val exception = assertFailsWith<InvalidPageSizeException> {
            normalizer.normalize(rawRequest(pageSize = "0"))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "pageSize")
        assertContains(message, "0")
    }

    @Test
    fun `given page size of zero and the ALLOW policy, when normalized, then page size is zero`() {
        val config = paginationConfig { unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ALLOW }
        val normalizer = testNormalizer(config = config)

        val result = normalizer.normalize(rawRequest(pageSize = "0"))

        assertEquals(0, result.pageSize)
    }

    @Test
    fun `given negative page size, when normalized, then InvalidPageSizeException is thrown`() {
        val normalizer = testNormalizer()

        val exception = assertFailsWith<InvalidPageSizeException> {
            normalizer.normalize(rawRequest(pageSize = "-1"))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "pageSize")
        assertContains(message, "-1")
    }

    // endregion

    // region Sort parser

    @Test
    fun `given a sort parser, when a request is normalized, then it is asked to read the raw sorts`() {
        var capturedConfig: PaginationConfig? = null
        var capturedRawSorts: List<String>? = null
        val config = paginationConfig()
        val normalizer = testNormalizer(
            config = config,
            sortParser = sortParserStub {
                onParse = { parserConfig, rawSorts ->
                    capturedConfig = parserConfig
                    capturedRawSorts = rawSorts
                    emptyList()
                }
            }
        )

        normalizer.normalize(rawRequest(sorts = listOf("name,asc", "title,desc")))

        assertSame(config, capturedConfig)
        assertEquals(listOf("name,asc", "title,desc"), capturedRawSorts)
    }

    @Test
    fun `given a sort parser, when a request is normalized, then what it returns becomes the request's sorts`() {
        val parsed = listOf(sort("read-by-the-parser", SortDirection.DESC))
        val normalizer = testNormalizer(sortParser = sortParserStub { onParse = { _, _ -> parsed } })

        val result = normalizer.normalize(rawRequest(sorts = listOf("anything")))

        assertEquals(parsed, result.sorts)
    }

    // endregion

    // region Cursor

    @Test
    fun `given null cursor, when normalized, then cursor is null`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(cursor = null))

        assertNull(result.cursor)
    }

    @Test
    fun `given blank cursor token, when normalized, then cursor is null`() {
        val normalizer = testNormalizer()

        val result = normalizer.normalize(rawRequest(cursor = "   "))

        assertNull(result.cursor)
    }

    @Test
    fun `given decodable cursor token, when normalized, then decoded cursor is carried through`() {
        val config = paginationConfig()
        val cursor = sortCursor(anchor("name", value = "Alice"), version = config.cursorVersion)
        val normalizer = testNormalizer(config = config, decodedCursor = cursor)

        val result = normalizer.normalize(rawRequest(cursor = "token"))

        assertEquals(cursor, result.cursor)
    }

    @Test
    fun `given invalid cursor token, when normalized, then InvalidCursorException is thrown`() {
        val normalizer = testNormalizer(decodedCursor = null)

        assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(cursor = "invalid"))
        }
    }

    @Test
    fun `given a serializer that throws, when normalized, then InvalidCursorException is thrown`() {
        val raised = IllegalStateException("a failure of the serializer's own")
        val normalizer = testNormalizer(
            cursorSerializer = sortCursorSerializerStub { onDeserialize = { throw raised } }
        )

        val exception = assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(cursor = "token"))
        }

        assertSame(raised, exception.cause)
    }

    @Test
    fun `given cursor with configured version, when normalized, then decoded cursor is carried through`() {
        val cursor = sortCursor(anchor("name", value = "Alice"), version = 3)
        val normalizer = testNormalizer(
            config = paginationConfig { cursorVersion = 3 },
            decodedCursor = cursor
        )

        val result = normalizer.normalize(rawRequest(cursor = "token"))

        assertEquals(cursor, result.cursor)
    }

    @Test
    fun `given cursor from an older version, when normalized, then InvalidCursorException is thrown`() {
        val cursor = sortCursor(anchor("name", value = "Alice"), version = 1)
        val normalizer = testNormalizer(
            config = paginationConfig { cursorVersion = 2 },
            decodedCursor = cursor
        )

        val exception = assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(cursor = "token"))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "1")
        assertContains(message, "2")
    }

    @Test
    fun `given cursor from an unknown newer version, when normalized, then InvalidCursorException is thrown`() {
        val config = paginationConfig { cursorVersion = 2 }
        val cursor = sortCursor(anchor("name", value = "Alice"), version = 9)
        val normalizer = testNormalizer(config = config, decodedCursor = cursor)

        val exception = assertFailsWith<InvalidCursorException> {
            normalizer.normalize(rawRequest(cursor = "token"))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "9")
        assertContains(message, "2")
    }

    // endregion
}