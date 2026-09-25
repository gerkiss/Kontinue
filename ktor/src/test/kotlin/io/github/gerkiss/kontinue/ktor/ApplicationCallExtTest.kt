package io.github.gerkiss.kontinue.ktor

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.core.helpers.sortCursor
import io.ktor.client.request.*
import io.ktor.server.routing.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ApplicationCallExtTest {

    /** The raw request the extension builds from [url]. */
    private fun rawRequestFor(url: String): RawPageRequest {
        var captured: RawPageRequest? = null

        testApplication {
            routing {
                get("/test") { captured = call.rawPageRequest() }
            }
            client.get(url)
        }

        return captured!!
    }

    /** The page request the extension produces for [url], or the failure it let through. */
    private fun pageRequestFor(url: String, pagination: Pagination): Result<PageRequest> {
        var result: Result<PageRequest>? = null

        testApplication {
            routing {
                get("/test") { result = runCatching { call.pageRequest(pagination) } }
            }
            client.get(url)
        }

        return result!!
    }

    // region limit

    @Test
    fun `given limit query param, when rawPageRequest is called, then pageSize is taken from it`() {
        val rawRequest = rawRequestFor("/test?limit=25")

        assertEquals("25", rawRequest.pageSize)
    }

    @Test
    fun `given no limit query param, when rawPageRequest is called, then pageSize is null`() {
        val rawRequest = rawRequestFor("/test")

        assertNull(rawRequest.pageSize)
    }

    // endregion

    // region cursor

    @Test
    fun `given cursor query param, when rawPageRequest is called, then cursor is taken from it`() {
        val rawRequest = rawRequestFor("/test?cursor=abc123")

        assertEquals("abc123", rawRequest.cursor)
    }

    @Test
    fun `given no cursor query param, when rawPageRequest is called, then cursor is null`() {
        val rawRequest = rawRequestFor("/test")

        assertNull(rawRequest.cursor)
    }

    // endregion

    // region sorts

    @Test
    fun `given single sort query param, when rawPageRequest is called, then it holds one sort`() {
        val rawRequest = rawRequestFor("/test?sort=name,asc")

        assertEquals(listOf("name,asc"), rawRequest.sorts)
    }

    @Test
    fun `given multiple sort query params, when rawPageRequest is called, then it holds all sorts in order`() {
        val rawRequest = rawRequestFor("/test?sort=name,asc&sort=title,desc")

        assertEquals(listOf("name,asc", "title,desc"), rawRequest.sorts)
    }

    @Test
    fun `given no sort query param, when rawPageRequest is called, then sorts is empty`() {
        val rawRequest = rawRequestFor("/test")

        assertEquals(emptyList(), rawRequest.sorts)
    }

    // endregion

    // region combined

    @Test
    fun `given all query params present, when rawPageRequest is called, then every value is taken from them`() {
        val rawRequest = rawRequestFor("/test?limit=10&cursor=token&sort=name,asc&sort=id,desc")

        assertEquals("10", rawRequest.pageSize)
        assertEquals("token", rawRequest.cursor)
        assertEquals(listOf("name,asc", "id,desc"), rawRequest.sorts)
    }

    // endregion

    // region pagination overload

    @Test
    fun `given query params, when pageRequest is called with a pagination, then the result is what that pagination makes of them`() {
        val config = paginationConfig { defaultPageSize = 20; maxPageSize = 50 }
        val pagination = Pagination(config)
        // The anchor matches the requested direction, as a real second page would. Normalizing does
        // not check that agreement; SortPlanBuilder.bindCursor does, under paginated().
        val anchor = anchor(field = "name", direction = SortDirection.DESC, value = "Ada")
        val cursor = sortCursor(anchor, version = config.cursorVersion)
        val token = DefaultSortCursorSerializer.serialize(cursor)

        val request = pageRequestFor("/test?limit=200&cursor=$token&sort=name,desc", pagination).getOrThrow()

        val expected = pagination.request(pageSize = "200", cursor = token, sorts = listOf("name,desc"))

        assertEquals(expected, request)
    }

    @Test
    fun `given a limit the pagination rejects, when pageRequest is called, then InvalidPageSizeException is thrown`() {
        val pagination = Pagination(paginationConfig())

        val result = pageRequestFor("/test?limit=abc", pagination)

        val exception = assertFailsWith<InvalidPageSizeException> { result.getOrThrow() }

        val message = exception.message.orEmpty()
        assertContains(message, "pageSize")
        assertContains(message, "abc")
    }

    // endregion
}
