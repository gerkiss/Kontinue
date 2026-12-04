package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private object TieBooks : Table("tie_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val archivedAt = long("archived_at").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
        field(archivedAt)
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

/** Joined but contributes no registry. */
private object TieTags : Table("tie_tags") {
    val bookId = integer("book_id") references TieBooks.id
    val label = varchar("label", 50)
}

/** Its key is an EntityID column, so the registry stores the unwrapped column behind it. */
private object TieAuthors : LongIdTable("tie_authors"), SortableTable {
    val name = varchar("name", 255)
    val country = varchar("country", 2)

    override val registry = sortFieldRegistry {
        field(name)
        field(country)
    }
}

/** A composite key, so a query can group by part of it. */
private object TieShelf : Table("tie_shelf"), SortableTable {
    val room = varchar("room", 10)
    val position = long("position")
    val label = varchar("label", 50)

    override val primaryKey = PrimaryKey(room, position)

    override val registry = sortFieldRegistry {
        field(label)
    }
}

/** Registers a sort field but declares no tie-breaker, which no query can page on. */
private object TieLedger : Table("tie_ledger"), SortableTable {
    val entryId = integer("entry_id")
    val category = varchar("category", 50)

    override val primaryKey = PrimaryKey(entryId)

    override val registry = SortFieldRegistry(fields = listOf(sortField(category)))
}

/** Aliases of the tables above, for the self-joins the tests below build. */
private val OtherReviews = TieReviews.alias("other_reviews")
private val OtherAuthors = TieAuthors.alias("other_authors")
private val OtherTags = TieTags.alias("other_tags")

/** Which tie-breaker a query is paged by, derived or given, and which queries have none. */
class TieBreakerResolverTest {

    private val resolver = DefaultTieBreakerResolver()

    // region derived tie-breaker

    @Test
    fun `given a single table, when the tie-breaker is resolved, then it is the table's key`() {
        val query = TieBooks.selectAll()

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.id"), names)
    }

    @Test
    fun `given a fan-out join, when the tie-breaker is resolved, then both tables' keys are in it`() {
        val query = booksWithReviews()

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.id", "tie_reviews.id"), names)
    }

    @Test
    fun `given two registries declaring the same tie-breaker field, when the tie-breaker is resolved, then the field is in it once`() {
        val query = TieBooks.selectAll()
        val captions = TieBooks.sortFieldRegistry {
            field(TieBooks.title, name = "caption")
            tieBreaker(TieBooks.id)
        }
        val registries = listOf(TieBooks.registry, captions)

        val tieBreaker = resolver.resolve(query, registries, explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.id"), names)
    }

    // endregion

    // region grouped query

    @Test
    fun `given a query grouped by a key, when the tie-breaker is resolved, then the grouping column is the tie-breaker`() {
        val query = TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
            .select(TieBooks.id, TieReviews.id.count())
            .groupBy(TieBooks.id)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.id"), names)
    }

    /**
     * The grain of a grouped query has nothing to do with the tables' own tie-breakers: here the
     * only registry tie-breaker is tie_books.id, which is not a grouping column, yet the query is
     * pageable on the column it groups by.
     */
    @Test
    fun `given a query grouped by a non-key column, when the tie-breaker is resolved, then that column is the tie-breaker`() {
        val query = TieBooks.select(TieBooks.title, TieBooks.id.count()).groupBy(TieBooks.title)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.title"), names)
    }

    /**
     * The idiom of listing every selected column in GROUP BY: the key is among them, so it
     * determines the rest and they add nothing to the order.
     */
    @Test
    fun `given a query grouped by its key and columns the key determines, when the tie-breaker is resolved, then only the key is the tie-breaker`() {
        val query = TieBooks.select(TieBooks.id, TieBooks.title).groupBy(TieBooks.id, TieBooks.title)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.id"), names)
    }

    /**
     * A column the key determines never reaches the order, so it does not have to be a registered
     * sort field either: tie_reviews.book_id is not registered.
     */
    @Test
    fun `given a query grouped by its key and an unregistered column, when the tie-breaker is resolved, then the key alone is the tie-breaker`() {
        val query = TieReviews.select(TieReviews.id, TieReviews.bookId).groupBy(TieReviews.id, TieReviews.bookId)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_reviews.id"), names)
    }

    /**
     * The driving table's key determines its own columns, but says nothing about a joined table's
     * column, which stays in the tie-breaker. This is the shape of a typical aggregate query, where
     * every selected column is listed in GROUP BY.
     */
    @Test
    fun `given a grouped query mixing a keyed table and a joined table's column, when the tie-breaker is resolved, then only the key and that column are the tie-breaker`() {
        val query = TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
            .select(TieBooks.id, TieBooks.title, TieReviews.rating)
            .groupBy(TieBooks.id, TieBooks.title, TieReviews.rating)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.id", "tie_reviews.rating"), names)
    }

    /**
     * Part of a composite key determines nothing: several shelf positions share a room, so the
     * label stays in the tie-breaker next to the room.
     */
    @Test
    fun `given a query grouped by part of a composite key and another column, when the tie-breaker is resolved, then both grouping columns are the tie-breaker`() {
        val query = TieShelf.select(TieShelf.room, TieShelf.label).groupBy(TieShelf.room, TieShelf.label)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_shelf.room", "tie_shelf.label"), names)
    }

    // endregion

    // region explicit tie-breaker

    @Test
    fun `given a fan-out join and an explicit tie-breaker, when the tie-breaker is resolved, then the explicit one replaces the derived one`() {
        val query = booksWithReviews()
        val explicitColumns = listOf(TieReviews.id)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_reviews.id"), names)
    }

    /**
     * The columns are passed in the reverse of the order they would be derived in, so that the
     * assertion can only pass if the given order is honoured rather than rebuilt from the registries.
     */
    @Test
    fun `given a composite explicit tie-breaker, when the tie-breaker is resolved, then the columns keep the order they were given`() {
        val query = booksWithReviews()
        val explicitColumns = listOf(TieReviews.id, TieBooks.id)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_reviews.id", "tie_books.id"), names)
    }

    @Test
    fun `given an explicit tie-breaker on an EntityID column, when the tie-breaker is resolved, then it matches the unwrapped column`() {
        val query = TieAuthors.selectAll()
        val explicitColumns = listOf(TieAuthors.id)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_authors.id"), names)
    }

    @Test
    fun `given a join to a table without a registry and an explicit tie-breaker, when the tie-breaker is resolved, then the explicit one is used`() {
        val query = TieBooks.join(TieTags, JoinType.INNER, TieBooks.id, TieTags.bookId).selectAll()
        val explicitColumns = listOf(TieBooks.id)

        val tieBreaker = resolver.resolve(query, listOf(TieBooks.registry), explicitColumns)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_books.id"), names)
    }

    // endregion

    // region aliased tables

    @Test
    fun `given a self-join, when the tie-breaker is resolved, then both sides' keys are in it`() {
        val query = reviewPairs()

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_reviews.id", "other_reviews.id"), names)
    }

    @Test
    fun `given a self-join and an aliased column as explicit tie-breaker, when the tie-breaker is resolved, then it names the alias`() {
        val query = reviewPairs()
        val explicitColumns = listOf(OtherReviews[TieReviews.id], TieReviews.id)

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("other_reviews.id", "tie_reviews.id"), names)
    }

    /**
     * An EntityID key is stored unwrapped, and unwrapping reaches through to the underlying table.
     * The tie-breaker still has to name the alias, or the order would point at the wrong side of
     * the join.
     */
    @Test
    fun `given a self-join over a table with an EntityID key, when the tie-breaker is resolved, then it carries the alias`() {
        val query = authorPairs()

        val tieBreaker = resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)

        val names = tieBreaker.map { it.name }
        assertEquals(listOf("tie_authors.id", "other_authors.id"), names)
    }

    // endregion

    // region rejected queries

    @Test
    fun `given a join to an aliased table without a registry, when the tie-breaker is resolved, then InvalidSortException is thrown`() {
        val query = TieBooks.join(OtherTags, JoinType.INNER, TieBooks.id, OtherTags[TieTags.bookId]).selectAll()

        val exception = assertFailsWith<InvalidSortException> {
            resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)
        }

        assertContains(exception.message.orEmpty(), "other_tags")
    }

    @Test
    fun `given a join to a table without a registry, when the tie-breaker is resolved, then InvalidSortException is thrown`() {
        val query = TieBooks.join(TieTags, JoinType.INNER, TieBooks.id, TieTags.bookId).selectAll()

        val exception = assertFailsWith<InvalidSortException> {
            resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)
        }

        assertContains(exception.message.orEmpty(), "tie_tags")
    }

    @Test
    fun `given a registry without a tie-breaker, when the tie-breaker is resolved, then InvalidSortException is thrown`() {
        val query = TieLedger.selectAll()

        val exception = assertFailsWith<InvalidSortException> {
            resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)
        }

        assertContains(exception.message.orEmpty(), "tieBreaker")
    }

    /** Every grouping column is needed to identify a row, so an unregistered one cannot be skipped. */
    @Test
    fun `given a query grouped by an unregistered column, when the tie-breaker is resolved, then InvalidSortException is thrown`() {
        val query = TieReviews.select(TieReviews.bookId, TieReviews.id.count()).groupBy(TieReviews.bookId)

        val exception = assertFailsWith<InvalidSortException> {
            resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)
        }

        assertContains(exception.message.orEmpty(), "tie_reviews.book_id")
    }

    @Test
    fun `given an explicit tie-breaker on an unregistered column, when the tie-breaker is resolved, then InvalidSortException is thrown`() {
        val query = booksWithReviews()
        val explicitColumns = listOf(TieReviews.bookId)

        val exception = assertFailsWith<InvalidSortException> {
            resolver.resolve(query, query.sortFieldRegistries(), explicitColumns)
        }

        assertContains(exception.message.orEmpty(), "tie_reviews.book_id")
    }

    /**
     * A nullable column is sortable, but it cannot be what makes a row unique: rows sharing a null
     * value in it are ordered by nothing that follows.
     */
    @Test
    fun `given an explicit tie-breaker on a nullable column, when the tie-breaker is resolved, then InvalidSortException is thrown`() {
        val query = TieBooks.selectAll()
        val explicitColumns = listOf(TieBooks.archivedAt)

        val exception = assertFailsWith<InvalidSortException> {
            resolver.resolve(query, query.sortFieldRegistries(), explicitColumns)
        }

        assertContains(exception.message.orEmpty(), "tie_books.archived_at")
    }

    @Test
    fun `given a projection without the tie-breaker column, when the tie-breaker is resolved, then InvalidSortException is thrown`() {
        val query = TieBooks.select(TieBooks.title)

        val exception = assertFailsWith<InvalidSortException> {
            resolver.resolve(query, query.sortFieldRegistries(), explicitColumns = null)
        }

        assertContains(exception.message.orEmpty(), "tie_books.id")
    }

    // endregion

    private fun booksWithReviews() =
        TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId).selectAll()

    /** Pairs every review with the reviews of the same book, itself included. */
    private fun reviewPairs() =
        TieReviews.join(OtherReviews, JoinType.INNER, TieReviews.bookId, OtherReviews[TieReviews.bookId])
            .select(TieReviews.id, TieReviews.rating, OtherReviews[TieReviews.id], OtherReviews[TieReviews.rating])

    /** The same shape over a table whose key is an EntityID column. */
    private fun authorPairs() =
        TieAuthors.join(OtherAuthors, JoinType.INNER, TieAuthors.country, OtherAuthors[TieAuthors.country])
            .select(TieAuthors.id, TieAuthors.name, OtherAuthors[TieAuthors.id], OtherAuthors[TieAuthors.name])
}
