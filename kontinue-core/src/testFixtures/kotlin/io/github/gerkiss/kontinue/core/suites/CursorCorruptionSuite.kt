package io.github.gerkiss.kontinue.core.suites

import io.github.gerkiss.kontinue.core.DefaultSortCursorSerializer
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.cursor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** One row of the `corruption_books` table. Its `score` is left null. */
data class CorruptionBookRow(val id: Int, val title: String)

/**
 * What an adapter provides to run [CursorCorruptionSuite]: a `corruption_books` table with `id` as its
 * primary key, a sort field registered for `title` and for the nullable floating-point `score`, and `id` as
 * its tie-breaker.
 */
interface CursorCorruptionHarness {

    /** Creates the table and inserts [rows]. */
    fun create(rows: List<CorruptionBookRow>)

    /** Drops the table. */
    fun drop()

    /** Selects every row of the table and reads each one's `title`. */
    val titles: PagedQuery<String>
}

// "O'Brien" carries an apostrophe of its own, so the binding has to hold for honest data too.
private val corruptionBookRows = listOf(
    CorruptionBookRow(1, "Alpha"),
    CorruptionBookRow(2, "Bravo"),
    CorruptionBookRow(3, "Charlie"),
    CorruptionBookRow(4, "Delta"),
    CorruptionBookRow(5, "O'Brien")
)

/**
 * A cursor is a token handed to a client, so whatever comes back is data the client chose. Anyone
 * can decode one, edit it and re-encode it, which is exactly what the tests below do.
 *
 * Two outcomes are acceptable for such a token: it is rejected as invalid, or it is read as an
 * ordinary value and narrows the query the way any other value would. What must never happen is a
 * crafted value changing the shape of the statement, or a page coming back that the ordering does
 * not justify.
 */
abstract class CursorCorruptionSuite {

    protected abstract val harness: CursorCorruptionHarness

    private val cursorSerializer = DefaultSortCursorSerializer

    @BeforeTest
    fun setup() {
        harness.create(corruptionBookRows)
    }

    @AfterTest
    fun teardown() {
        harness.drop()
    }

    // region crafted values stay values

    /**
     * The value reaches the statement as a bound parameter, so the quotes it contains close
     * nothing. Were it interpolated into the SQL, the appended `OR '1'='1'` would match every row
     * and "Alpha" would come back alongside the rows that genuinely follow it.
     */
    @Test
    fun `given a cursor value crafted to break out of its string literal, when paginated, then it narrows the query as an ordinary value`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(
            anchor("corruption_books.title", SortDirection.ASC, value = "Alpha' OR '1'='1"),
            anchor("corruption_books.id", SortDirection.ASC, value = "1"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val page = harness.titles.page(pagination, craftedRequest)

        assertEquals(listOf("Bravo", "Charlie", "Delta", "O'Brien"), page.items)
    }

    /**
     * Nothing sorts after this value, so the page is empty — and the table it names is still there
     * afterwards, which is the assertion that matters.
     */
    @Test
    fun `given a cursor value carrying a statement terminator, when paginated, then nothing is executed beyond the query`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(
            anchor("corruption_books.title", SortDirection.ASC, value = "zzz'; DROP TABLE corruption_books; --"),
            anchor("corruption_books.id", SortDirection.ASC, value = "5"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val page = harness.titles.page(pagination, craftedRequest)

        val remaining = harness.titles.count()
        assertEquals(emptyList(), page.items)
        assertEquals(5, remaining)
    }

    /** The same binding is what lets a legitimate apostrophe survive a round trip. */
    @Test
    fun `given a title containing an apostrophe, when paged past it, then the cursor round-trips`() {
        val pagination = Pagination(paginationConfig())
        val firstRequest = pagination.request("4", sorts = listOf("title,asc"))
        val firstPage = harness.titles.page(pagination, firstRequest)

        val secondRequest = pagination.request("4", cursor = firstPage.nextCursor, sorts = listOf("title,asc"))
        val secondPage = harness.titles.page(pagination, secondRequest)

        assertEquals(listOf("Alpha", "Bravo", "Charlie", "Delta"), firstPage.items)
        assertEquals(listOf("O'Brien"), secondPage.items)
    }

    // endregion

    // region rejected tokens

    @Test
    fun `given a cursor value the column's type cannot read, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(anchor("corruption_books.id", SortDirection.ASC, value = "not-a-number"), version = config.cursorVersion)
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("id,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            harness.titles.page(pagination, craftedRequest)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "corruption_books.id")
        assertContains(message, "not-a-number")
    }

    @Test
    fun `given a cursor anchored on a field the request does not sort by, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(anchor("corruption_books.score", value = "1.0"), version = config.cursorVersion)
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            harness.titles.page(pagination, craftedRequest)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "corruption_books.score")
        assertContains(message, "corruption_books.title")
    }

    @Test
    fun `given a cursor anchored with a direction the request does not sort by, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(
            anchor("corruption_books.title", SortDirection.DESC, value = "Alpha"),
            anchor("corruption_books.id", SortDirection.ASC, value = "1"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            harness.titles.page(pagination, craftedRequest)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "corruption_books.title,desc")
        assertContains(message, "corruption_books.title,asc")
    }

    @Test
    fun `given a cursor carrying null for a non-nullable field, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(
            anchor("corruption_books.title", SortDirection.ASC, value = null),
            anchor("corruption_books.id", SortDirection.ASC, value = "1"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            harness.titles.page(pagination, craftedRequest)
        }

        assertContains(exception.message.orEmpty(), "corruption_books.title")
    }

    // endregion
}
