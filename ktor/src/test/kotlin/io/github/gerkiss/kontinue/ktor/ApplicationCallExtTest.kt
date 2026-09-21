package io.github.gerkiss.kontinue.ktor

import io.ktor.client.request.*
import io.ktor.server.routing.*
import io.ktor.server.testing.*
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PaginationException
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorAnchor
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.cursor.DefaultSortCursorSerializer
import io.github.gerkiss.kontinue.ktor.stubs.pageRequestNormalizerStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ApplicationCallExtTest {

    /** The raw request the extension builds from [url], as handed to the normalizer. */
    private fun rawRequestFor(url: String): RawPageRequest {
        var captured: RawPageRequest? = null
        val normalizer = pageRequestNormalizerStub {
            onNormalize = { raw ->
                captured = raw
                PageRequest(pageSize = 0, sorts = emptyList(), cursor = null)
            }
        }

        testApplication {
            routing {
                get("/test") { call.pageRequest(normalizer) }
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
    fun `given limit query param, when pageRequest is called, then rawRequest has pageSize set`() {
        val rawRequest = rawRequestFor("/test?limit=25")

        assertEquals("25", rawRequest.pageSize)
    }

    @Test
    fun `given no limit query param, when pageRequest is called, then rawRequest has null pageSize`() {
        val rawRequest = rawRequestFor("/test")

        assertNull(rawRequest.pageSize)
    }

    // endregion

    // region cursor

    @Test
    fun `given cursor query param, when pageRequest is called, then rawRequest has cursor set`() {
        val rawRequest = rawRequestFor("/test?cursor=abc123")

        assertEquals("abc123", rawRequest.cursor)
    }

    @Test
    fun `given no cursor query param, when pageRequest is called, then rawRequest has null cursor`() {
        val rawRequest = rawRequestFor("/test")

        assertNull(rawRequest.cursor)
    }

    // endregion

    // region sorts

    @Test
    fun `given single sort query param, when pageRequest is called, then rawRequest has one sort`() {
        val rawRequest = rawRequestFor("/test?sort=name,asc")

        assertEquals(listOf("name,asc"), rawRequest.sorts)
    }

    @Test
    fun `given multiple sort query params, when pageRequest is called, then rawRequest has all sorts in order`() {
        val rawRequest = rawRequestFor("/test?sort=name,asc&sort=title,desc")

        assertEquals(listOf("name,asc", "title,desc"), rawRequest.sorts)
    }

    @Test
    fun `given no sort query param, when pageRequest is called, then rawRequest has empty sorts`() {
        val rawRequest = rawRequestFor("/test")

        assertEquals(emptyList(), rawRequest.sorts)
    }

    // endregion

    // region combined

    @Test
    fun `given all query params present, when pageRequest is called, then rawRequest captures all values correctly`() {
        val rawRequest = rawRequestFor("/test?limit=10&cursor=token&sort=name,asc&sort=id,desc")

        assertEquals("10", rawRequest.pageSize)
        assertEquals("token", rawRequest.cursor)
        assertEquals(listOf("name,asc", "id,desc"), rawRequest.sorts)
    }

    // endregion

    // region pagination overload
    
    @Test
    fun `given query params, when pageRequest is called with a pagination, then the result is what that pagination makes of them`() {
        val pagination = Pagination(PaginationConfig(defaultPageSize = 20, maxPageSize = 50))
        val anchor = SortCursorAnchor(field = "name", direction = SortDirection.ASC, value = "Ada")
        val token = DefaultSortCursorSerializer.serialize(SortCursor(anchors = listOf(anchor)))
        val expected = pagination.normalizeRequest(
            RawPageRequest(pageSize = "200", cursor = token, sorts = listOf("name,desc"))
        )

        val request = pageRequestFor("/test?limit=200&cursor=$token&sort=name,desc", pagination).getOrThrow()

        assertEquals(expected, request)
    }

    @Test
    fun `given a limit the pagination rejects, when pageRequest is called, then the failure reaches the caller`() {
        val pagination = Pagination(PaginationConfig())

        val result = pageRequestFor("/test?limit=abc", pagination)

        assertFailsWith<PaginationException> { result.getOrThrow() }
    }

    // endregion
}
