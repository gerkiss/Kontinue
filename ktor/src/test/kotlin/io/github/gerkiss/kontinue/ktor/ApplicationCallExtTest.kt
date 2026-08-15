package io.github.gerkiss.kontinue.ktor

import io.ktor.client.request.*
import io.ktor.server.routing.*
import io.ktor.server.testing.*
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.ktor.stubs.pageRequestNormalizerStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ApplicationCallExtTest {

    private fun testRequest(
        url: String,
        captureBlock: (RawPageRequest) -> Unit
    ) {
        var captured: RawPageRequest? = null

        val pageRequestNormalizer = pageRequestNormalizerStub {
            onNormalize = { raw ->
                captured = raw
                PageRequest(
                    pageSize = 0,
                    normalizedSorts = emptyList(),
                    removedSorts = emptyList(),
                    addedSorts = emptyList()
                )
            }
        }

        testApplication {
            routing {
                get("/test") {
                    call.pageRequest(pageRequestNormalizer)
                }
            }
            client.get(url)
        }

        captureBlock(captured!!)
    }

    // region limit

    @Test
    fun `given limit query param, when pageRequest called, then rawRequest has pageSize set`() {
        testRequest("/test?limit=25") { captured ->
            assertEquals("25", captured.pageSize)
        }
    }

    @Test
    fun `given no limit query param, when pageRequest called, then rawRequest has null pageSize`() {
        testRequest("/test") { captured ->
            assertNull(captured.pageSize)
        }
    }

    // endregion

    // region cursor

    @Test
    fun `given cursor query param, when pageRequest called, then rawRequest has cursor set`() {
        testRequest("/test?cursor=abc123") { captured ->
            assertEquals("abc123", captured.cursor)
        }
    }

    @Test
    fun `given no cursor query param, when pageRequest called, then rawRequest has null cursor`() {
        testRequest("/test") { captured ->
            assertNull(captured.cursor)
        }
    }

    // endregion

    // region sorts

    @Test
    fun `given single sort query param, when pageRequest called, then rawRequest has one sort`() {
        testRequest("/test?sort=name,asc") { captured ->
            assertEquals(listOf("name,asc"), captured.sorts)
        }
    }

    @Test
    fun `given multiple sort query params, when pageRequest called, then rawRequest has all sorts in order`() {
        testRequest("/test?sort=name,asc&sort=title,desc") { captured ->
            assertEquals(listOf("name,asc", "title,desc"), captured.sorts)
        }
    }

    @Test
    fun `given no sort query param, when pageRequest called, then rawRequest has empty sorts`() {
        testRequest("/test") { captured ->
            assertEquals(emptyList(), captured.sorts)
        }
    }

    // endregion

    // region combined

    @Test
    fun `given all query params present, when pageRequest called, then rawRequest captures all values correctly`() {
        testRequest("/test?limit=10&cursor=token&sort=name,asc&sort=id,desc") { captured ->
            assertEquals("10", captured.pageSize)
            assertEquals("token", captured.cursor)
            assertEquals(listOf("name,asc", "id,desc"), captured.sorts)
        }
    }

    // endregion
}