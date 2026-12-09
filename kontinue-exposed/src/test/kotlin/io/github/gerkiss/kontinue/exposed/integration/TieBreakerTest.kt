package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.suites.PagedQuery
import io.github.gerkiss.kontinue.core.suites.TieBreakerHarness
import io.github.gerkiss.kontinue.core.suites.TieBreakerRows
import io.github.gerkiss.kontinue.core.suites.TieBreakerSuite
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.pagedQuery
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.core.dao.id.UuidTable
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.ExperimentalUuidApi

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

@OptIn(ExperimentalUuidApi::class)
private class ExposedTieBreakerHarness(private val database: Database) : TieBreakerHarness {

    override fun create(rows: TieBreakerRows) {
        transaction(database) {
            SchemaUtils.create(TieBooks, TieReviews, TieIsbn, TieSession, TieShelf)

            rows.books.forEach { row ->
                TieBooks.insert {
                    it[TieBooks.id] = row.id
                    it[TieBooks.title] = row.title
                }
            }
            rows.reviews.forEach { row ->
                TieReviews.insert {
                    it[TieReviews.id] = row.id
                    it[TieReviews.bookId] = row.bookId
                    it[TieReviews.rating] = row.rating
                }
            }
            rows.isbns.forEach { row ->
                TieIsbn.insert {
                    it[TieIsbn.isbn] = row.isbn
                    it[TieIsbn.title] = row.title
                }
            }
            rows.sessions.forEach { row ->
                TieSession.insert {
                    it[TieSession.id] = row.id
                    it[TieSession.label] = row.label
                }
            }
            rows.shelves.forEach { row ->
                TieShelf.insert {
                    it[TieShelf.room] = row.room
                    it[TieShelf.position] = row.position
                    it[TieShelf.label] = row.label
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(TieShelf, TieSession, TieIsbn, TieReviews, TieBooks) }
    }

    override val bookReviews: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId).selectAll() },
        row = { it[TieReviews.id] }
    )

    override val ratingGroups: PagedQuery<Pair<Int, Int>> = pagedQuery(
        database = database,
        query = {
            TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                .select(TieBooks.id, TieReviews.rating, TieReviews.id.count())
                .groupBy(TieBooks.id, TieReviews.rating)
        },
        row = { it[TieBooks.id] to it[TieReviews.rating] }
    )

    override val reviewPairs: PagedQuery<Pair<Int, Int>> = pagedQuery(
        database = database,
        query = {
            TieReviews.join(OtherReviews, JoinType.INNER, TieReviews.bookId, OtherReviews[TieReviews.bookId])
                .select(TieReviews.id, TieReviews.rating, OtherReviews[TieReviews.id], OtherReviews[TieReviews.rating])
        },
        row = { it[TieReviews.id] to it[OtherReviews[TieReviews.id]] }
    )

    override val isbns: PagedQuery<String> = pagedQuery(
        database = database,
        query = { TieIsbn.selectAll() },
        row = { it[TieIsbn.isbn] }
    )

    override val sessionLabels: PagedQuery<String> = pagedQuery(
        database = database,
        query = { TieSession.selectAll() },
        row = { it[TieSession.label] }
    )

    override val shelfKeys: PagedQuery<Pair<String, Long>> = pagedQuery(
        database = database,
        query = { TieShelf.selectAll() },
        row = { it[TieShelf.room] to it[TieShelf.position] }
    )
}

/**
 * Two of the three authors share a country, so joining the authors on the country repeats their key,
 * which is an EntityID column.
 */
class TieBreakerTest : TieBreakerSuite() {
    override val harness: TieBreakerHarness = ExposedTieBreakerHarness(TestDatabase.default)

    @BeforeTest
    fun setupAuthors() {
        withDatabaseContext {
            SchemaUtils.create(TieAuthors)

            listOf("Ann" to "HU", "Bob" to "HU", "Cid" to "SK").forEach { (name, country) ->
                TieAuthors.insert {
                    it[TieAuthors.name] = name
                    it[TieAuthors.country] = country
                }
            }
        }
    }

    @AfterTest
    fun teardownAuthors() {
        withDatabaseContext { SchemaUtils.drop(TieAuthors) }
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

    /** Pairs every author with the authors of the same country, itself included. */
    private fun authorPairs() =
        TieAuthors.join(OtherAuthors, JoinType.INNER, TieAuthors.country, OtherAuthors[TieAuthors.country])
            .select(TieAuthors.id, TieAuthors.name, OtherAuthors[TieAuthors.id], OtherAuthors[TieAuthors.name])
}
