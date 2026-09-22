package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.cursor.DefaultSortCursorSerializer
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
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
    fun `given a serializer, when a request carries a cursor, then that serializer reads the token`() {
        var capturedToken: String? = null
        val anchor = SortCursorAnchor(field = "name", direction = SortDirection.ASC, value = "Ada")
        val serializer = sortCursorSerializerStub {
            onDeserialize = { token ->
                capturedToken = token
                SortCursor(anchors = listOf(anchor))
            }
        }
        val pagination = Pagination(paginationConfig(), serializer)

        val request = pagination.normalizeRequest(rawRequest(pageSize = "10", cursor = "token"))

        assertEquals("token", capturedToken)
        assertEquals(listOf(anchor), request.cursor?.anchors)
    }

    // endregion
}
