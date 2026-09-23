package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.cursor.DefaultSortCursorSerializer
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
import io.github.gerkiss.kontinue.core.stubs.sortParserStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class PaginationTest {

    private fun rawRequest(pageSize: String? = null, cursor: String? = null, sorts: List<String> = emptyList()) =
        RawPageRequest(pageSize = pageSize, cursor = cursor, sorts = sorts)

    // region defaults

    @Test
    fun `given no arguments, when pagination is created, then it carries the default config and serializer`() {
        val pagination = Pagination()

        assertEquals(PaginationConfig(), pagination.config)
        assertSame(DefaultSortCursorSerializer, pagination.cursorSerializer)
    }

    // endregion

    // region wiring

    @Test
    fun `given a config, when a request is normalized, then that config decides the outcome`() {
        val pagination = Pagination(paginationConfig { maxPageSize = 30 })

        val request = pagination.normalizeRequest(rawRequest(pageSize = "200"))

        assertEquals(30, request.pageSize)
    }

    @Test
    fun `given a sort parser, when a request carries sorts, then that parser reads them`() {
        var capturedRawSorts: List<String>? = null
        val parser = sortParserStub {
            onParse = { _, rawSorts ->
                capturedRawSorts = rawSorts
                listOf(SortSpec("read-by-the-parser", SortDirection.DESC))
            }
        }
        val pagination = Pagination(paginationConfig(), sortParser = parser)

        val request = pagination.normalizeRequest(rawRequest(pageSize = "10", sorts = listOf("anything")))

        assertEquals(listOf("anything"), capturedRawSorts)
        assertEquals(listOf(SortSpec("read-by-the-parser", SortDirection.DESC)), request.sorts)
    }

    @Test
    fun `given a serializer, when a request carries a cursor, then that serializer reads the token`() {
        var capturedToken: String? = null
        val anchor = SortCursorAnchor(field = "name", direction = SortDirection.ASC, value = "Ada")
        val serializer = sortCursorSerializerStub {
            onDeserialize = { token ->
                capturedToken = token
                SortCursor(anchors = listOf(anchor))
            }
        }
        val pagination = Pagination(paginationConfig(), cursorSerializer = serializer)

        val request = pagination.normalizeRequest(rawRequest(pageSize = "10", cursor = "token"))

        assertEquals("token", capturedToken)
        assertEquals(listOf(anchor), request.cursor?.anchors)
    }

    // endregion
}
