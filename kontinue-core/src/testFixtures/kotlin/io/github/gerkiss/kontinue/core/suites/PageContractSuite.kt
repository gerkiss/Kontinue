package io.github.gerkiss.kontinue.core.suites

import io.github.gerkiss.kontinue.core.DuplicateSortPolicy
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.UnlimitedPageSizePolicy
import io.github.gerkiss.kontinue.core.UnsupportedSortFieldPolicy
import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.cursor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.rawRequest
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.core.stubs.sortCursorSerializerStub
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** One row of the `page_contract_books` table. */
data class PageContractBookRow(val id: Int, val title: String, val score: Double?)

/**
 * What an adapter provides to run [PageContractSuite]: a `page_contract_books` table with `id` as its
 * primary key, sort fields for `title` and the nullable floating-point `score`, and `id` as its
 * tie-breaker.
 */
interface PageContractHarness {

    /** Creates the table and inserts [rows]. */
    fun create(rows: List<PageContractBookRow>)

    /** Drops the table. */
    fun drop()

    /** Selects every row of the table and reads each one whole. */
    val books: PagedQuery<PageContractBookRow>
}

private val pageContractBookRows = listOf(
    PageContractBookRow(1, "Alpha", 9.0),
    PageContractBookRow(2, "Bravo", 7.0),
    PageContractBookRow(3, "Charlie", null),
    PageContractBookRow(4, "Delta", 8.0),
    PageContractBookRow(5, "Echo", null)
)

/**
 * What a page holds for a request: its rows, the cursor to the next one, and the metadata that says
 * how the requested sorts were applied.
 */
abstract class PageContractSuite {

    protected abstract val harness: PageContractHarness

    @BeforeTest
    fun setup() {
        harness.create(pageContractBookRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region page size bounds

    @Test
    fun `given page size 0, when paginated, then all rows returned and nextCursor is null`() {
        val config = paginationConfig { unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ALLOW }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "0", sorts = listOf("id,asc"))

        val page = harness.books.page(pagination, request)

        assertEquals(5, page.items.size)
        assertNull(page.nextCursor)
    }

    @Test
    fun `given page size 0 with cursor, when paginated, then remaining rows are returned and nextCursor is null`() {
        val config = paginationConfig { unlimitedPageSizePolicy = UnlimitedPageSizePolicy.ALLOW }
        val pagination = Pagination(config)
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstRequest = pagination.normalizeRequest(rawRequest)
        val firstPage = harness.books.page(pagination, firstRequest)
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(rawRequest.copy(pageSize = "0", cursor = firstPage.nextCursor))
        val secondPage = harness.books.page(pagination, secondRequest)
        val ids = secondPage.items.map { it.id }

        assertEquals(listOf(3, 4, 5), ids)
        assertNull(secondPage.nextCursor)
    }

    @Test
    fun `given the largest page size the configuration allows, when paginated, then all rows are returned`() {
        val config = paginationConfig { maxPageSize = Int.MAX_VALUE - 1 }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "${Int.MAX_VALUE - 1}", sorts = listOf("id,asc"))

        val page = harness.books.page(pagination, request)

        assertEquals(5, page.items.size)
        assertNull(page.nextCursor)
    }

    // endregion

    // region first page

    @Test
    fun `given page size smaller than total rows, when first page fetched, then correct items are returned`() {
        val pagination = Pagination(paginationConfig())
        val request = pagination.request(pageSize = "2", sorts = listOf("id,desc"))

        val page = harness.books.page(pagination, request)
        val ids = page.items.map { it.id }

        assertEquals(listOf(5, 4), ids)
    }

    @Test
    fun `given page size equal to total rows, when first page fetched, then nextCursor is null`() {
        val pagination = Pagination(paginationConfig())
        val request = pagination.request(pageSize = "5", sorts = listOf("id,asc"))

        val page = harness.books.page(pagination, request)

        assertNull(page.nextCursor)
        assertEquals(5, page.items.size)
    }

    @Test
    fun `given page size smaller than total rows, when first page fetched, then nextCursor is not null`() {
        val config = paginationConfig()
        var capturedCursor: SortCursor? = null
        val serializer = sortCursorSerializerStub {
            onSerialize = {
                capturedCursor = it
                "token"
            }
        }
        val pagination = Pagination(config, cursorSerializer = serializer)
        val request = pagination.request(pageSize = "2", sorts = listOf("id,asc"))

        val page = harness.books.page(pagination, request)

        val expected = cursor(
            anchor("page_contract_books.id", SortDirection.ASC, value = "2"),
            version = config.cursorVersion
        )
        assertEquals(expected, capturedCursor)
        assertEquals("token", page.nextCursor)
    }

    // endregion

    // region cursor-based next page

    @Test
    fun `given cursor from first page, when next page fetched, then returns continuation`() {
        val pagination = Pagination(paginationConfig())
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstRequest = pagination.normalizeRequest(rawRequest)
        val firstPage = harness.books.page(pagination, firstRequest)
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        val secondPage = harness.books.page(pagination, secondRequest)
        val ids = secondPage.items.map { it.id }

        assertEquals(listOf(3, 4), ids)
    }

    @Test
    fun `given cursor from second page, when last page fetched, then nextCursor is null`() {
        val pagination = Pagination(paginationConfig())
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstRequest = pagination.normalizeRequest(rawRequest)
        val firstPage = harness.books.page(pagination, firstRequest)
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        val secondPage = harness.books.page(pagination, secondRequest)
        assertNotNull(secondPage.nextCursor)

        val thirdRequest = pagination.normalizeRequest(rawRequest.copy(cursor = secondPage.nextCursor))
        val thirdPage = harness.books.page(pagination, thirdRequest)
        val ids = thirdPage.items.map { it.id }

        assertEquals(listOf(5), ids)
        assertNull(thirdPage.nextCursor)
    }

    /**
     * The version travels in the token itself, so a deployment that has moved on rejects the pages
     * it handed out earlier instead of continuing them under rules that changed underneath.
     */
    @Test
    fun `given cursor issued under an earlier cursor version, when read back by a newer config, then InvalidCursorException is thrown`() {
        val issuingConfig = paginationConfig { cursorVersion = 1 }
        val issuing = Pagination(issuingConfig)
        val rawRequest = rawRequest(pageSize = "2", sorts = listOf("id,asc"))
        val firstPage = harness.books.page(issuing, issuing.normalizeRequest(rawRequest))
        assertNotNull(firstPage.nextCursor)

        val readingConfig = paginationConfig { cursorVersion = 2 }
        val reading = Pagination(readingConfig)

        val exception = assertFailsWith<InvalidCursorException> {
            reading.normalizeRequest(rawRequest.copy(cursor = firstPage.nextCursor))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "1")
        assertContains(message, "2")
    }

    // endregion

    // region nullable field

    @Test
    fun `given a nullable sort field and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val request = pagination.request(sorts = listOf("score,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            harness.books.page(pagination, request)
        }

        assertContains(exception.message.orEmpty(), "score")
    }

    // endregion

    // region page metadata

    @Test
    fun `given known sort field, when paginated, then field is in appliedSorts`() {
        val pagination = Pagination(paginationConfig())
        val request = pagination.request(pageSize = "5", sorts = listOf("title,asc"))

        val page = harness.books.page(pagination, request)

        val appliedFields = page.metadata.appliedSorts.map { it.field }
        assertContains(appliedFields, "page_contract_books.title")
    }

    @Test
    fun `given unknown sort field and the IGNORE policy, when paginated, then field is in ignoredSorts`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("unknown,asc"))

        val page = harness.books.page(pagination, request)

        val ignoredFields = page.metadata.ignoredSorts.map { it.field }
        assertContains(ignoredFields, "unknown")
    }

    @Test
    fun `given unknown sort field and the IGNORE policy, when paging with the returned cursor, then the next page continues`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }
        val pagination = Pagination(config)
        val sorts = listOf("unknown,asc", "title,asc")
        val firstRequest = pagination.request(pageSize = "2", sorts = sorts)
        val firstPage = harness.books.page(pagination, firstRequest)
        assertNotNull(firstPage.nextCursor)

        val secondRequest = pagination.request(pageSize = "2", cursor = firstPage.nextCursor, sorts = sorts)
        val secondPage = harness.books.page(pagination, secondRequest)

        val firstTitles = firstPage.items.map { it.title }
        val secondTitles = secondPage.items.map { it.title }
        assertEquals(listOf("Alpha", "Bravo"), firstTitles)
        assertEquals(listOf("Charlie", "Delta"), secondTitles)
    }

    @Test
    fun `given unknown sort field and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("unknown,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            harness.books.page(pagination, request)
        }

        assertContains(exception.message.orEmpty(), "unknown")
    }

    /**
     * The tie-breaker truncates whatever follows it, so an unknown field placed after it would
     * escape the policy if the two ran in the other order.
     */
    @Test
    fun `given unknown sort field after the tie-breaker and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("id,asc", "unknown,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            harness.books.page(pagination, request)
        }

        assertContains(exception.message.orEmpty(), "unknown")
    }

    @Test
    fun `given no sorts requested, when paginated, then tie-breaker is in addedSorts`() {
        val pagination = Pagination(paginationConfig())
        val request = pagination.request(pageSize = "5", sorts = emptyList())

        val page = harness.books.page(pagination, request)

        val addedFields = page.metadata.addedSorts.map { it.field }
        assertContains(addedFields, "page_contract_books.id")
    }

    @Test
    fun `given sort field after tie-breaker, when paginated, then trailing field is in removedSorts`() {
        val pagination = Pagination(paginationConfig())
        val request = pagination.request(pageSize = "5", sorts = listOf("id,asc", "title,asc"))

        val page = harness.books.page(pagination, request)

        val removedFields = page.metadata.removedSorts.map { it.field }
        assertContains(removedFields, "page_contract_books.title")
    }

    /**
     * The duplicate policy reads names that a registry has already resolved, so it cannot be
     * escaped by spelling one of the two occurrences differently.
     */
    @Test
    fun `given the same field sorted twice under different spellings and the ERROR policy, when paginated, then InvalidSortException is thrown`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.ERROR }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("title,asc", "page_contract_books.title,desc"))

        val exception = assertFailsWith<InvalidSortException> {
            harness.books.page(pagination, request)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "page_contract_books.title")
        assertContains(message, "duplicateSortPolicy")
    }

    @Test
    fun `given a duplicate sort and the FIRST_WINS policy, when paginated, then the dropped sort is in duplicateSorts`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }
        val pagination = Pagination(config)
        val request = pagination.request(pageSize = "5", sorts = listOf("title,asc", "title,desc"))

        val page = harness.books.page(pagination, request)

        val duplicates = page.metadata.duplicateSorts.map { it.field to it.direction }
        assertEquals(listOf("page_contract_books.title" to SortDirection.DESC), duplicates)
    }

    // endregion
}
