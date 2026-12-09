package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyAnchors
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlySorts
import io.github.gerkiss.kontinue.core.helpers.cursor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
import io.github.gerkiss.kontinue.core.stubs.sortParserStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertSame

class PaginationTest {

    // region defaults

    @Test
    fun `given no arguments, when pagination is created, then it carries the default config and serializer`() {
        val pagination = Pagination()

        assertEquals(PaginationConfig(), pagination.config)
        assertSame(DefaultSortCursorSerializer, pagination.cursorSerializer)
    }

    @Test
    fun `given the default serializer and a token that is not a cursor at all, when a request is normalized, then InvalidCursorException is thrown`() {
        val pagination = Pagination(paginationConfig())

        assertFailsWith<InvalidCursorException> {
            pagination.request("10", cursor = "not-a-cursor", sorts = listOf("title,asc"))
        }
    }

    // endregion

    // region wiring

    @Test
    fun `given a config, when a request is normalized, then that config decides the outcome`() {
        val config = paginationConfig { maxPageSize = 30 }
        val pagination = Pagination(config)

        val request = pagination.request(pageSize = "200")

        assertEquals(30, request.pageSize)
    }

    @Test
    fun `given a sort parser, when a request carries sorts, then that parser reads them`() {
        var capturedRawSorts: List<String>? = null
        val parser = sortParserStub {
            onParse = { _, rawSorts ->
                capturedRawSorts = rawSorts
                listOf(sort("read-by-the-parser", SortDirection.DESC))
            }
        }
        val pagination = Pagination(paginationConfig(), sortParser = parser)

        val request = pagination.request(pageSize = "10", sorts = listOf("anything"))

        assertEquals(listOf("anything"), capturedRawSorts)
        request.sorts.assertHasOnlySorts(sort("read-by-the-parser", SortDirection.DESC))
    }

    @Test
    fun `given a serializer, when a request carries a cursor, then that serializer reads the token`() {
        val config = paginationConfig()
        var capturedToken: String? = null
        val anchor = anchor("name", value = "Ada")
        val serializer = sortCursorSerializerStub {
            onDeserialize = { token ->
                capturedToken = token
                cursor(anchor, version = config.cursorVersion)
            }
        }
        val pagination = Pagination(config, cursorSerializer = serializer)

        val request = pagination.request(pageSize = "10", cursor = "token")

        assertEquals("token", capturedToken)
        assertNotNull(request.cursor)
        request.cursor.assertHasOnlyAnchors(anchor)
    }

    // endregion
}
