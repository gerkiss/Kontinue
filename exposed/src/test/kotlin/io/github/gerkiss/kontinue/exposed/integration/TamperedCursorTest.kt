package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.DefaultSortCursorSerializer
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.cursor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private object TamperBooks : Table("tamper_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val score = double("score").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
        field(score)
    }
}

/**
 * A cursor is a token handed to a client, so whatever comes back is data the client chose. Anyone
 * can decode one, edit it and re-encode it, which is exactly what the tests below do.
 *
 * Two outcomes are acceptable for such a token: it is rejected as invalid, or it is read as an
 * ordinary value and narrows the query the way any other value would. What must never happen is a
 * crafted value changing the shape of the statement, or a page coming back that the ordering does
 * not justify.
 */
class TamperedCursorTest {

    private val cursorSerializer = DefaultSortCursorSerializer

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(TamperBooks)

            // "O'Brien" carries an apostrophe of its own, so the binding has to hold for honest data too.
            listOf(1 to "Alpha", 2 to "Bravo", 3 to "Charlie", 4 to "Delta", 5 to "O'Brien")
                .forEach { (key, name) ->
                    TamperBooks.insert {
                        it[id] = key
                        it[title] = name
                    }
                }
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(TamperBooks) }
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
            anchor("tamper_books.title", SortDirection.ASC, value = "Alpha' OR '1'='1"),
            anchor("tamper_books.id", SortDirection.ASC, value = "1"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val page = withDatabaseContext { TamperBooks.selectAll().paginated(pagination, craftedRequest) }

        val titles = page.items.map { it[TamperBooks.title] }
        assertEquals(listOf("Bravo", "Charlie", "Delta", "O'Brien"), titles)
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
            anchor("tamper_books.title", SortDirection.ASC, value = "zzz'; DROP TABLE tamper_books; --"),
            anchor("tamper_books.id", SortDirection.ASC, value = "5"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val page = withDatabaseContext { TamperBooks.selectAll().paginated(pagination, craftedRequest) }

        val titles = page.items.map { it[TamperBooks.title] }
        val remaining = withDatabaseContext { TamperBooks.selectAll().count() }
        assertEquals(emptyList(), titles)
        assertEquals(5, remaining)
    }

    /** The same binding is what lets a legitimate apostrophe survive a round trip. */
    @Test
    fun `given a title containing an apostrophe, when paged past it, then the cursor round-trips`() {
        val pagination = Pagination(paginationConfig())
        val firstRequest = pagination.request("4", sorts = listOf("title,asc"))
        val firstPage = withDatabaseContext { TamperBooks.selectAll().paginated(pagination, firstRequest) }

        val secondRequest = pagination.request("4", cursor = firstPage.nextCursor, sorts = listOf("title,asc"))
        val secondPage = withDatabaseContext { TamperBooks.selectAll().paginated(pagination, secondRequest) }

        val firstTitles = firstPage.items.map { it[TamperBooks.title] }
        val secondTitles = secondPage.items.map { it[TamperBooks.title] }
        assertEquals(listOf("Alpha", "Bravo", "Charlie", "Delta"), firstTitles)
        assertEquals(listOf("O'Brien"), secondTitles)
    }

    // endregion

    // region rejected tokens

    @Test
    fun `given a token that is not a cursor at all, when normalized, then InvalidCursorException is thrown`() {
        val pagination = Pagination(paginationConfig())

        assertFailsWith<InvalidCursorException> {
            pagination.request("10", cursor = "not-a-cursor", sorts = listOf("title,asc"))
        }
    }

    @Test
    fun `given a cursor value the column's type cannot read, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(anchor("tamper_books.id", SortDirection.ASC, value = "not-a-number"), version = config.cursorVersion)
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("id,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            withDatabaseContext { TamperBooks.selectAll().paginated(pagination, craftedRequest) }
        }

        val message = exception.message.orEmpty()
        assertContains(message, "tamper_books.id")
        assertContains(message, "not-a-number")
    }

    @Test
    fun `given a cursor anchored on a field the request does not sort by, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(anchor("tamper_books.score", value = "1.0"), version = config.cursorVersion)
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            withDatabaseContext { TamperBooks.selectAll().paginated(pagination, craftedRequest) }
        }

        val message = exception.message.orEmpty()
        assertContains(message, "tamper_books.score")
        assertContains(message, "tamper_books.title")
    }

    @Test
    fun `given a cursor anchored with a direction the request does not sort by, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(
            anchor("tamper_books.title", SortDirection.DESC, value = "Alpha"),
            anchor("tamper_books.id", SortDirection.ASC, value = "1"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            withDatabaseContext { TamperBooks.selectAll().paginated(pagination, craftedRequest) }
        }

        val message = exception.message.orEmpty()
        assertContains(message, "tamper_books.title,desc")
        assertContains(message, "tamper_books.title,asc")
    }

    @Test
    fun `given a cursor carrying null for a non-nullable field, when paginated, then InvalidCursorException is thrown`() {
        val config = paginationConfig()
        val pagination = Pagination(config)
        val cursor = cursor(
            anchor("tamper_books.title", SortDirection.ASC, value = null),
            anchor("tamper_books.id", SortDirection.ASC, value = "1"),
            version = config.cursorVersion
        )
        val token = cursorSerializer.serialize(cursor)

        val craftedRequest = pagination.request("10", cursor = token, sorts = listOf("title,asc"))

        val exception = assertFailsWith<InvalidCursorException> {
            withDatabaseContext { TamperBooks.selectAll().paginated(pagination, craftedRequest) }
        }

        assertContains(exception.message.orEmpty(), "tamper_books.title")
    }

    // endregion
}
