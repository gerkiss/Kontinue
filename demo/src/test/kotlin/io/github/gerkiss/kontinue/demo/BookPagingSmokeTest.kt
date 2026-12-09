package io.github.gerkiss.kontinue.demo

import io.github.gerkiss.kontinue.demo.books.data.table.Authors
import io.github.gerkiss.kontinue.demo.books.data.table.Books
import io.github.gerkiss.kontinue.demo.books.data.table.Reviews
import io.github.gerkiss.kontinue.demo.books.presentation.dto.BookPairResponse
import io.github.gerkiss.kontinue.demo.books.presentation.dto.BookResponse
import io.github.gerkiss.kontinue.demo.books.presentation.dto.ErrorResponse
import io.github.gerkiss.kontinue.demo.books.presentation.dto.PageResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.testApplication
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The three modules wired together the way an application wires them: a request arrives as Ktor
 * query parameters, `Pagination` reaches the route through Koin, and the page comes back over a
 * real Exposed query as JSON.
 *
 * What only this level can show: that a cursor survives the round trip as a query parameter, that
 * the `ktor` module's `pageRequest` and the `exposed` module's `paginated` agree, and that a
 * request the library refuses reaches the client as a 400. How paging itself behaves — null
 * ordering, corrupted cursors, column types, fan-out joins — is the exposed module's own tests.
 *
 * The demo loads its rows at startup with explicit ids and its in-memory database outlives the
 * application, so each test drops the schema afterwards; without it a second startup would insert
 * the same ids again.
 */
class BookPagingSmokeTest {

    @AfterTest
    fun dropSchema() {
        transaction { SchemaUtils.drop(Reviews, Books, Authors) }
    }

    /** Runs [block] against the demo application, over a client that reads the JSON it answers with. */
    private fun smokeTest(block: suspend HttpClient.() -> Unit) = testApplication {
        application { module() }
        createClient { install(ContentNegotiation) { json() } }.block()
    }

    private suspend fun HttpClient.okResponse(url: String): HttpResponse {
        val response = get(url)

        assertEquals(HttpStatusCode.OK, response.status, url)
        return response
    }

    private suspend fun HttpClient.booksPage(url: String): PageResponse<BookResponse> = okResponse(url).body()

    private suspend fun HttpClient.pairsPage(url: String): PageResponse<BookPairResponse> = okResponse(url).body()

    private suspend fun HttpClient.allBooks(): List<BookResponse> = okResponse("books/all").body()

    /** The body of a request the library refuses, once the 400 itself has been checked. */
    private suspend fun HttpClient.refusalFor(url: String): ErrorResponse {
        val response = get(url)

        assertEquals(HttpStatusCode.BadRequest, response.status, url)
        return response.body()
    }

    // region a page and its cursor

    @Test
    fun `given a page size, when the first page is requested, then it holds that many rows`() = smokeTest {
        val page = booksPage("books/page?limit=3")

        assertEquals(3, page.items.size)
    }

    @Test
    fun `given more rows than fit, when the first page is requested, then it carries a cursor`() = smokeTest {
        val page = booksPage("books/page?limit=3")

        assertNotNull(page.nextCursor)
    }

    @Test
    fun `given every row fits, when the page is requested, then it carries no cursor`() = smokeTest {
        val page = booksPage("books/page?limit=100")

        assertNull(page.nextCursor)
    }

    // endregion

    // region paging through

    @Test
    fun `given three rows per page, when paged to the end, then every row is visited exactly once`() = smokeTest {
        val expected = allBooks().map { it.id }

        val visited = pageThrough("books/page?limit=3") { booksPage(it) }.map { it.id }

        assertEquals(expected.size, visited.size)
        assertEquals(expected.toSet(), visited.toSet())
    }

    @Test
    fun `given a join that fans out, when paged to the end, then every pair is visited exactly once`() = smokeTest {
        val visited = pageThrough("books/same-author/page?limit=3") { pairsPage(it) }
            .map { it.bookId to it.otherBookId }

        assertTrue(visited.isNotEmpty(), "The join returned nothing to page through")
        assertEquals(visited.size, visited.toSet().size)
    }

    @Test
    fun `given a descending sort, when paged to the end, then the rows arrive in that order`() = smokeTest {
        val titles = pageThrough("books/page?limit=3&sort=title,desc") { booksPage(it) }.map { it.title }

        assertEquals(titles.sortedDescending(), titles)
    }

    // endregion

    // region refused requests

    @Test
    fun `given a sort field no table registers, when requested, then the answer names it`() = smokeTest {
        val error = refusalFor("books/page?sort=nonexistent")

        assertContains(error.error, "nonexistent")
    }

    @Test
    fun `given a page size that is not a number, when requested, then the answer names it`() = smokeTest {
        val error = refusalFor("books/page?limit=abc")

        assertContains(error.error, "abc")
    }

    @Test
    fun `given a cursor this application did not issue, when requested, then the request is refused`() = smokeTest {
        refusalFor("books/page?cursor=not-a-cursor")
    }

    // endregion

    /** Walks every page, following each cursor into the next request. */
    private suspend fun <T> HttpClient.pageThrough(
        url: String,
        fetch: suspend (String) -> PageResponse<T>
    ): List<T> {
        val visited = mutableListOf<T>()
        var cursor: String? = null

        do {
            val page = fetch(if (cursor == null) url else "$url&cursor=$cursor")
            visited += page.items
            cursor = page.nextCursor
        } while (cursor != null)

        return visited
    }
}
