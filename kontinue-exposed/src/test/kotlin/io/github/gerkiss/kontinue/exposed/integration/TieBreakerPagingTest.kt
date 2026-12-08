package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

private object TieBooks : Table("tie_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
    }
}

/** One row per review once joined, so the driving table's key repeats. */
private object TieReviews : Table("tie_reviews"), SortableTable {
    val id = integer("id")
    val bookId = integer("book_id") references TieBooks.id
    val rating = integer("rating")

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(rating)
    }
}

/** Its key is an EntityID column. */
private object TieAuthors : LongIdTable("tie_authors"), SortableTable {
    val name = varchar("name", 255)
    val country = varchar("country", 2)

    override val registry = sortFieldRegistry {
        field(name)
        field(country)
    }
}

/** A key that is neither generated nor numeric. */
private object TieIsbn : Table("tie_isbn"), SortableTable {
    val isbn = varchar("isbn", 20)
    val title = varchar("title", 255)

    override val primaryKey = PrimaryKey(isbn)

    override val registry = sortFieldRegistry {
        field(title)
    }
}

/** A UUID key behind an EntityID column. */
@OptIn(ExperimentalUuidApi::class)
private object TieSession : UuidTable("tie_session"), SortableTable {
    val label = varchar("label", 50)

    override val registry = sortFieldRegistry {
        field(label)
    }
}

/** A composite key mixing a text and a numeric column. */
private object TieShelf : Table("tie_shelf"), SortableTable {
    val room = varchar("room", 10)
    val position = long("position")
    val label = varchar("label", 50)

    override val primaryKey = PrimaryKey(room, position)

    override val registry = sortFieldRegistry {
        field(label)
    }
}

private val OtherReviews = TieReviews.alias("other_reviews")
private val OtherAuthors = TieAuthors.alias("other_authors")

/**
 * Paging end to end on the tie-breakers a query derives or is given: joins and self-joins that fan
 * out, grouping that leaves several groups per key, and primary keys that are not numbers.
 *
 * Two books have three reviews each, and two of the three authors share a country, so joining on
 * the book or the country repeats the driving table's key.
 */
class TieBreakerPagingTest {

    @OptIn(ExperimentalUuidApi::class)
    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(TieBooks, TieReviews, TieAuthors, TieIsbn, TieSession, TieShelf)

            // Inserted out of key order, so paging can only come out sorted if the key is honoured.
            listOf("978-3" to "Gamma", "978-1" to "Alpha", "978-5" to "Epsilon", "978-2" to "Beta")
                .forEach { (key, name) ->
                    TieIsbn.insert {
                        it[isbn] = key
                        it[title] = name
                    }
                }

            listOf("B" to 2L, "A" to 1L, "B" to 1L, "A" to 2L, "A" to 3L)
                .forEach { (r, p) ->
                    TieShelf.insert {
                        it[room] = r
                        it[position] = p
                        it[label] = "$r$p"
                    }
                }

            listOf(3, 1, 4, 2).forEach { n ->
                TieSession.insert {
                    it[id] = Uuid.parse("00000000-0000-0000-0000-00000000000$n")
                    it[label] = "session-$n"
                }
            }

            TieAuthors.insert {
                it[name] = "Ann"
                it[country] = "HU"
            }
            TieAuthors.insert {
                it[name] = "Bob"
                it[country] = "HU"
            }
            TieAuthors.insert {
                it[name] = "Cid"
                it[country] = "SK"
            }

            TieBooks.insert {
                it[id] = 1
                it[title] = "Alpha"
            }
            TieBooks.insert {
                it[id] = 2
                it[title] = "Bravo"
            }

            (1..6).forEach { n ->
                TieReviews.insert {
                    it[id] = n
                    it[bookId] = if (n <= 3) 1 else 2
                    it[rating] = n
                }
            }
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(TieShelf, TieSession, TieIsbn, TieAuthors, TieReviews, TieBooks) }
    }

    // region fan-out joins

    @Test
    fun `given a fan-out join and title ascending, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val ids = pageThroughReviewIds(pagination, "title,asc")

        assertEquals(listOf(1, 2, 3, 4, 5, 6), ids)
    }

    // endregion

    // region grouping

    @Test
    fun `given a query grouped by a key and a non-key column, when paged through, then every group is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val query = {
            TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                .select(TieBooks.id, TieReviews.rating, TieReviews.id.count())
                .groupBy(TieBooks.id, TieReviews.rating)
        }

        val groups = pageThrough(pagination, query) { it[TieBooks.id] to it[TieReviews.rating] }

        assertEquals(listOf(1 to 1, 1 to 2, 1 to 3, 2 to 4, 2 to 5, 2 to 6), groups)
    }

    // endregion

    // region self-joins

    @Test
    fun `given a fan-out self-join, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val pairs = pageThroughReviewPairs(pagination)

        val expected = listOf(
            1 to 1, 1 to 2, 1 to 3, 2 to 1, 2 to 2, 2 to 3, 3 to 1, 3 to 2, 3 to 3,
            4 to 4, 4 to 5, 4 to 6, 5 to 4, 5 to 5, 5 to 6, 6 to 4, 6 to 5, 6 to 6
        )
        assertEquals(expected, pairs)
    }

    @Test
    fun `given a fan-out self-join and a composite explicit tie-breaker led by the other side, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)
        val tieBreaker = listOf(OtherReviews[TieReviews.id], TieReviews.id)

        val pairs = pageThroughReviewPairs(pagination, tieBreaker)

        val expected = listOf(
            1 to 1, 2 to 1, 3 to 1, 1 to 2, 2 to 2, 3 to 2, 1 to 3, 2 to 3, 3 to 3,
            4 to 4, 5 to 4, 6 to 4, 4 to 5, 5 to 5, 6 to 5, 4 to 6, 5 to 6, 6 to 6
        )
        assertEquals(expected, pairs)
    }

    @Test
    fun `given a fan-out self-join over a table with an EntityID key, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val pairs = pageThrough(pagination, ::authorPairs) {
            it[TieAuthors.id].value.toInt() to it[OtherAuthors[TieAuthors.id]].value.toInt()
        }

        assertEquals(listOf(1 to 1, 1 to 2, 2 to 1, 2 to 2, 3 to 3), pairs)
    }

    // endregion

    // region primary keys that are not numbers

    @Test
    fun `given a text primary key, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val isbns = pageThrough(pagination, { TieIsbn.selectAll() }) { it[TieIsbn.isbn] }

        assertEquals(listOf("978-1", "978-2", "978-3", "978-5"), isbns)
    }

    @Test
    fun `given a UUID primary key, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val labels = pageThrough(pagination, { TieSession.selectAll() }) { it[TieSession.label] }

        assertEquals(listOf("session-1", "session-2", "session-3", "session-4"), labels)
    }

    @Test
    fun `given a composite primary key of mixed types, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val keys = pageThrough(pagination, { TieShelf.selectAll() }) { it[TieShelf.room] to it[TieShelf.position] }

        assertEquals(listOf("A" to 1L, "A" to 2L, "A" to 3L, "B" to 1L, "B" to 2L), keys)
    }

    // endregion

    /** Pairs every review with the reviews of the same book, itself included. */
    private fun reviewPairs() =
        TieReviews.join(OtherReviews, JoinType.INNER, TieReviews.bookId, OtherReviews[TieReviews.bookId])
            .select(TieReviews.id, TieReviews.rating, OtherReviews[TieReviews.id], OtherReviews[TieReviews.rating])

    /** The same shape over a table whose key is an EntityID column, joined on the shared country. */
    private fun authorPairs() =
        TieAuthors.join(OtherAuthors, JoinType.INNER, TieAuthors.country, OtherAuthors[TieAuthors.country])
            .select(TieAuthors.id, TieAuthors.name, OtherAuthors[TieAuthors.id], OtherAuthors[TieAuthors.name])

    private fun pageThroughReviewIds(pagination: Pagination, vararg sorts: String): List<Int> = pageThrough(
        pagination,
        query = { TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId).selectAll() },
        sorts = sorts.toList()
    ) { it[TieReviews.id] }

    private fun pageThroughReviewPairs(pagination: Pagination, tieBreaker: List<Column<*>>? = null): List<Pair<Int, Int>> =
        pageThrough(pagination, ::reviewPairs, tieBreaker = tieBreaker) { it[TieReviews.id] to it[OtherReviews[TieReviews.id]] }
}
