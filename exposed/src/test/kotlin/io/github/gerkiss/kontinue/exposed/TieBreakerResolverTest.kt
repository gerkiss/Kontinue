package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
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
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.uuid.ExperimentalUuidApi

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

/** Aliases of the tables above, for the self-joins the tests below build. */
private val OtherReviews = TieReviews.alias("other_reviews")
private val OtherAuthors = TieAuthors.alias("other_authors")
private val OtherTags = TieTags.alias("other_tags")

/** A key that is neither generated nor numeric, so the erased sort field cannot assume a number. */
private object TieIsbn : Table("tie_isbn"), SortableTable {
    val isbn = varchar("isbn", 20)
    val title = varchar("title", 255)

    override val primaryKey = PrimaryKey(isbn)

    override val registry = sortFieldRegistry {
        field(title)
    }
}

/** A generated key that is not a number either, and reaches the sort field through EntityID. */
@OptIn(ExperimentalUuidApi::class)
private object TieSession : UuidTable("tie_session"), SortableTable {
    val label = varchar("label", 50)

    override val registry = sortFieldRegistry {
        field(label)
    }
}

/** A composite key mixing a text and a numeric column, which no single placeholder type fits. */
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

class TieBreakerResolverTest {

    private val pagination = Pagination(paginationConfig())

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(
                TieBooks,
                TieReviews,
                TieTags,
                TieLedger,
                TieAuthors,
                TieIsbn,
                TieSession,
                TieShelf
            )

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

            (1..4).forEach { n -> TieSession.insert { it[label] = "session-$n" } }

            // Two authors share a country, so joining on it fans out.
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

            (1..3).forEach { n ->
                TieReviews.insert {
                    it[id] = n
                    it[bookId] = 1
                    it[rating] = n
                }
            }
            (4..6).forEach { n ->
                TieReviews.insert {
                    it[id] = n
                    it[bookId] = 2
                    it[rating] = n
                }
            }

            (1..6).forEach { n ->
                TieLedger.insert {
                    it[entryId] = n
                    it[category] = if (n <= 3) "food" else "rent"
                }
            }
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext {
            SchemaUtils.drop(
                TieShelf,
                TieSession,
                TieIsbn,
                TieAuthors,
                TieLedger,
                TieTags,
                TieReviews,
                TieBooks
            )
        }
    }

    // region derived tie-breaker

    @Test
    fun `given single table, when paginated, then the table's tie-breaker is applied`() {
        val page = withDatabaseContext {
            TieBooks.selectAll().paginated(
                pagination = pagination,
                request = pagination.request("1")
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_books.id"), applied)
    }

    @Test
    fun `given fan-out join, when paged through, then every row is returned exactly once`() {
        val seen = pageThroughJoin(pageSize = 2)

        assertEquals((1..6).toList(), seen.sorted())
    }

    @Test
    fun `given fan-out join, when paginated, then both tables' keys are in the tie-breaker`() {
        val page = withDatabaseContext {
            joinedQuery().paginated(
                pagination = pagination,
                request = pagination.request("2", sorts = listOf("title,asc"))
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_books.title", "tie_books.id", "tie_reviews.id"), applied)
    }

    /**
     * A key column read off [org.jetbrains.exposed.v1.core.Table.primaryKey] has no static value
     * type, so its sort field is built with a placeholder one. These two walk a text key and a
     * mixed composite key end to end, where a placeholder that reached a real cast would break:
     * the value travels from the row into the cursor and back into the WHERE clause.
     */
    @Test
    fun `given a text primary key, when paged through, then every row is returned exactly once`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val seen = pageThrough(pagination, { TieIsbn.selectAll() }) { it[TieIsbn.isbn] }

        assertEquals(listOf("978-1", "978-2", "978-3", "978-5"), seen)
    }

    @OptIn(ExperimentalUuidApi::class)
    @Test
    fun `given a generated UUID primary key, when paged through, then every row is returned exactly once`() {
        val expected = withDatabaseContext { TieSession.selectAll().map { it[TieSession.id].value } }
        val seen = pageThrough(pagination, { TieSession.selectAll() }) { it[TieSession.id].value }

        assertEquals(expected.sorted(), seen.sorted())
        assertEquals(expected.size, seen.toSet().size)
    }

    @Test
    fun `given a composite primary key of mixed types, when paged through, then every row is returned exactly once`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val pagination = Pagination(config)

        val seen = pageThrough(pagination, { TieShelf.selectAll() }) { it[TieShelf.room] to it[TieShelf.position] }

        assertEquals(listOf("A" to 1L, "A" to 2L, "A" to 3L, "B" to 1L, "B" to 2L), seen)
    }

    // endregion

    // region grouped query

    @Test
    fun `given grouped query, when paginated, then the grouping columns are the tie-breaker`() {
        val page = withDatabaseContext {
            TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                .select(TieBooks.id, TieReviews.id.count())
                .groupBy(TieBooks.id)
                .paginated(
                    pagination = pagination,
                    request = pagination.request("1")
                )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_books.id"), applied)
    }

    /**
     * The grain of a grouped query has nothing to do with the tables' own tie-breakers: here the
     * only registry tie-breaker is tie_books.id, which is not a grouping column, yet the query is
     * perfectly pageable on the column it groups by.
     */
    @Test
    fun `given a query grouped by a non-key column, when paginated, then that column is the tie-breaker`() {
        val page = withDatabaseContext {
            TieBooks.select(TieBooks.title, TieBooks.id.count())
                .groupBy(TieBooks.title)
                .paginated(
                    pagination = pagination,
                    request = pagination.request("1")
                )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_books.title"), applied)
    }

    /**
     * The idiom of listing every selected column in GROUP BY: the key is among them, so it
     * determines the rest and they add nothing to the order.
     */
    @Test
    fun `given a query grouped by its key and columns the key determines, when paginated, then only the key is the tie-breaker`() {
        val page = withDatabaseContext {
            TieBooks.select(TieBooks.id, TieBooks.title)
                .groupBy(TieBooks.id, TieBooks.title)
                .paginated(
                    pagination = pagination,
                    request = pagination.request("1")
                )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_books.id"), applied)
    }

    /**
     * The same reduction is what keeps such a query workable at all: a column the key determines
     * never reaches the order, so it does not have to be a registered sort field either.
     */
    @Test
    fun `given a query grouped by its key and an unregistered column, when paginated, then the key alone is enough`() {
        val page = withDatabaseContext {
            TieReviews.select(TieReviews.id, TieReviews.bookId)
                .groupBy(TieReviews.id, TieReviews.bookId)
                .paginated(
                    pagination = pagination,
                    request = pagination.request("2")
                )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_reviews.id"), applied)
    }

    /**
     * The reduction is per table: the driving table's key hides its own columns, but says nothing
     * about a joined table's column, which stays in the tie-breaker. This is the shape of a typical
     * aggregate query, where every selected column is listed in GROUP BY.
     */
    @Test
    fun `given a grouped query mixing a keyed table and a joined table's column, when paginated, then only the key and that column are the tie-breaker`() {
        val page = withDatabaseContext {
            TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                .select(TieBooks.id, TieBooks.title, TieReviews.rating)
                .groupBy(TieBooks.id, TieBooks.title, TieReviews.rating)
                .paginated(
                    pagination = pagination,
                    request = pagination.request("2")
                )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_books.id", "tie_reviews.rating"), applied)
    }

    /**
     * Grouping by a key plus a column the key does not determine produces several groups per key,
     * so the key alone repeats across rows and cannot order them. Both grouping columns have to be
     * in the tie-breaker for a page to land between groups rather than inside one.
     */
    @Test
    fun `given a query grouped by a key and a non-key column, when paged through, then every group is returned exactly once`() {
        val seen = pageThrough(
            pagination,
            query = {
                TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                    .select(TieBooks.id, TieReviews.rating, TieReviews.id.count())
                    .groupBy(TieBooks.id, TieReviews.rating)
            }
        ) { it[TieBooks.id] to it[TieReviews.rating] }

        assertEquals(listOf(1 to 1, 1 to 2, 1 to 3, 2 to 4, 2 to 5, 2 to 6), seen.inOrder())
    }

    // endregion

    // region explicit tie-breaker

    @Test
    fun `given explicit tie-breaker, when paginated, then it replaces the derived one`() {
        val page = withDatabaseContext {
            joinedQuery().paginated(
                pagination = pagination,
                request = pagination.request("2"),
                tieBreaker = listOf(TieReviews.id)
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_reviews.id"), applied)
    }

    /**
     * The columns are passed in the reverse of the order they would be derived in, so that the
     * assertion can only pass if the given order is honoured rather than rebuilt from the registries.
     */
    @Test
    fun `given composite explicit tie-breaker, when paginated, then the columns keep the order they were given`() {
        val page = withDatabaseContext {
            joinedQuery().paginated(
                pagination = pagination,
                request = pagination.request("2"),
                tieBreaker = listOf(TieReviews.id, TieBooks.id)
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_reviews.id", "tie_books.id"), applied)
    }

    @Test
    fun `given composite explicit tie-breaker, when paged through, then every row is returned exactly once`() {
        val seen = pageThroughJoin(pageSize = 2, tieBreaker = listOf(TieReviews.id, TieBooks.id))

        assertEquals((1..6).toList(), seen.sorted())
    }

    @Test
    fun `given explicit tie-breaker on an EntityID column, when paginated, then it matches the unwrapped column`() {
        val page = withDatabaseContext {
            TieAuthors.selectAll().paginated(
                pagination = pagination,
                request = pagination.request("1"),
                tieBreaker = listOf(TieAuthors.id)
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_authors.id"), applied)
    }

    @Test
    fun `given explicit tie-breaker on an unregistered column, when paginated, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                joinedQuery().paginated(
                    pagination = pagination,
                    request = pagination.request("2"),
                    tieBreaker = listOf(TieReviews.bookId)
                )
            }
        }

        assertContains(exception.message.orEmpty(), "tie_reviews.book_id")
    }

    @Test
    fun `given explicit tie-breaker, when joining a table without a registry, then it is accepted`() {
        val page = withDatabaseContext {
            TieBooks.join(TieTags, JoinType.INNER, TieBooks.id, TieTags.bookId)
                .selectAll()
                .paginated(
                    pagination = pagination,
                    registries = listOf(TieBooks.registry),
                    request = pagination.request("2"),
                    tieBreaker = listOf(TieBooks.id)
                )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_books.id"), applied)
    }

    // endregion

    // region aliased tables

    @Test
    fun `given a self-join, when paginated, then both sides' keys are in the tie-breaker`() {
        val page = withDatabaseContext {
            reviewPairs().paginated(
                pagination = pagination,
                request = pagination.request("2")
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_reviews.id", "other_reviews.id"), applied)
    }

    /**
     * The alias is what tells the two halves of the join apart. Both sides' keys are needed,
     * because one review's key repeats once per pair it takes part in.
     */
    @Test
    fun `given a fan-out self-join, when paged through, then every row is returned exactly once`() {
        val expected = withDatabaseContext { reviewPairs().map { it.reviewPair() } }
        val seen = pageThrough(pagination, ::reviewPairs) { it.reviewPair() }

        assertEquals(expected.inOrder(), seen.inOrder())
    }

    @Test
    fun `given an aliased table, when the client sorts by its qualified field name, then that side is sorted`() {
        val page = withDatabaseContext {
            reviewPairs().paginated(
                pagination = pagination,
                request = pagination.request("2", sorts = listOf("other_reviews.rating,desc"))
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("other_reviews.rating", "tie_reviews.id", "other_reviews.id"), applied)
    }

    @Test
    fun `given an aliased column as explicit tie-breaker, when paginated, then it is accepted`() {
        val page = withDatabaseContext {
            reviewPairs().paginated(
                pagination = pagination,
                request = pagination.request("2"),
                tieBreaker = listOf(OtherReviews[TieReviews.id], TieReviews.id)
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("other_reviews.id", "tie_reviews.id"), applied)
    }

    /**
     * An EntityID key is stored unwrapped, and unwrapping reaches through to the underlying table.
     * The tie-breaker still has to name the alias, or the order would point at the wrong side of
     * the join.
     */
    @Test
    fun `given an aliased table with an EntityID key, when paginated, then the tie-breaker carries the alias`() {
        val page = withDatabaseContext {
            authorPairs().paginated(
                pagination = pagination,
                request = pagination.request("2")
            )
        }

        val applied = page.metadata.appliedSorts.map { it.field }
        assertEquals(listOf("tie_authors.id", "other_authors.id"), applied)
    }

    @Test
    fun `given a fan-out self-join on an EntityID key, when paged through, then every row is returned exactly once`() {
        val expected = withDatabaseContext { authorPairs().map { it.authorPair() } }
        val seen = pageThrough(pagination, ::authorPairs) { it.authorPair() }

        assertEquals(expected.inOrder(), seen.inOrder())
    }

    // endregion

    // region rejected queries

    @Test
    fun `given an aliased table without a registry, when paginated, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieBooks.join(OtherTags, JoinType.INNER, TieBooks.id, OtherTags[TieTags.bookId])
                    .selectAll()
                    .paginated(
                        pagination = pagination,
                        request = pagination.request("2")
                    )
            }
        }

        assertContains(exception.message.orEmpty(), "other_tags")
    }

    @Test
    fun `given a registry without a tie-breaker, when paginated, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieLedger.selectAll().paginated(
                    pagination = pagination,
                    request = pagination.request("2", sorts = listOf("category,asc"))
                )
            }
        }

        assertContains(exception.message.orEmpty(), "tieBreaker")
    }

    @Test
    fun `given a joined table without a registry, when paginated, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieBooks.join(TieTags, JoinType.INNER, TieBooks.id, TieTags.bookId)
                    .selectAll()
                    .paginated(
                        pagination = pagination,
                        request = pagination.request("2")
                    )
            }
        }

        assertContains(exception.message.orEmpty(), "tie_tags")
    }

    /**
     * Every grouping column is needed to identify a row, so an unregistered one cannot be skipped.
     * The message is asserted because several conditions here raise the same exception type.
     */
    @Test
    fun `given a query grouped by an unregistered column, when paginated, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieReviews.select(TieReviews.bookId, TieReviews.id.count())
                    .groupBy(TieReviews.bookId)
                    .paginated(
                        pagination = pagination,
                        request = pagination.request("1")
                    )
            }
        }

        assertContains(exception.message.orEmpty(), "tie_reviews.book_id")
    }

    /**
     * A nullable column is sortable, but it cannot be what makes a row unique: rows sharing a null
     * value in it are ordered by nothing that follows.
     */
    @Test
    fun `given an explicit tie-breaker on a nullable column, when paginated, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieBooks.selectAll()
                    .paginated(
                        pagination = pagination,
                        request = pagination.request("2"),
                        tieBreaker = listOf(TieBooks.archivedAt)
                    )
            }
        }

        assertContains(exception.message.orEmpty(), "tie_books.archived_at")
    }

    @Test
    fun `given a projection without the tie-breaker column, when paginated, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieBooks.select(TieBooks.title)
                    .paginated(
                        pagination = pagination,
                        request = pagination.request("2")
                    )
            }
        }

        assertContains(exception.message.orEmpty(), "tie_books.id")
    }

    // endregion

    private fun joinedQuery() =
        TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId).selectAll()

    /** Pairs every review with the reviews of the same book, itself included. */
    private fun reviewPairs() =
        TieReviews.join(OtherReviews, JoinType.INNER, TieReviews.bookId, OtherReviews[TieReviews.bookId])
            .select(TieReviews.id, TieReviews.rating, OtherReviews[TieReviews.id], OtherReviews[TieReviews.rating])

    /** The same shape over a table whose key is an EntityID column. */
    private fun authorPairs() =
        TieAuthors.join(OtherAuthors, JoinType.INNER, TieAuthors.country, OtherAuthors[TieAuthors.country])
            .select(TieAuthors.id, TieAuthors.name, OtherAuthors[TieAuthors.id], OtherAuthors[TieAuthors.name])

    private fun ResultRow.reviewPair() = this[TieReviews.id] to this[OtherReviews[TieReviews.id]]

    private fun ResultRow.authorPair() =
        this[TieAuthors.id].value.toInt() to this[OtherAuthors[TieAuthors.id]].value.toInt()

    private fun List<Pair<Int, Int>>.inOrder() = sortedWith(compareBy({ it.first }, { it.second }))

    private fun pageThroughJoin(pageSize: Int, tieBreaker: List<Column<*>>? = null): List<Int> = pageThrough(
        pagination = pagination,
        query = { joinedQuery() },
        pageSize = pageSize,
        sorts = listOf("title,asc"),
        tieBreaker = tieBreaker
    ) { it[TieReviews.id] }
}
