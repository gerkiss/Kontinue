package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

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

/** Joined but contributes no registry. */
private object TieTags : Table("tie_tags") {
    val bookId = integer("book_id") references TieBooks.id
    val label = varchar("label", 50)
}

/** Its key is an EntityID column, so the registry stores the unwrapped column behind it. */
private object TieAuthors : LongIdTable("tie_authors"), SortableTable {
    val name = varchar("name", 255)

    override val registry = sortFieldRegistry {
        field(name)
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

    private val pagination = Pagination(paginationConfig { defaultSortDirection = SortDirection.ASC })

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(TieBooks, TieReviews, TieTags, TieLedger, TieAuthors)

            TieAuthors.insert { it[name] = "Ann" }
            TieAuthors.insert { it[name] = "Bob" }

            TieBooks.insert { it[id] = 1; it[title] = "Alpha" }
            TieBooks.insert { it[id] = 2; it[title] = "Bravo" }

            (1..3).forEach { n -> TieReviews.insert { it[id] = n; it[bookId] = 1; it[rating] = n } }
            (4..6).forEach { n -> TieReviews.insert { it[id] = n; it[bookId] = 2; it[rating] = n } }

            (1..6).forEach { n -> TieLedger.insert { it[entryId] = n; it[category] = if (n <= 3) "food" else "rent" } }
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(TieAuthors, TieLedger, TieTags, TieReviews, TieBooks) }
    }

    private fun request(pageSize: String, cursor: String? = null, sorts: List<String> = emptyList()) =
        pagination.normalizeRequest(RawPageRequest(pageSize = pageSize, cursor = cursor, sorts = sorts))

    // region derived tie-breaker

    @Test
    fun `given single table, when paginated, then the table's tie-breaker is applied`() {
        val page = withDatabaseContext { TieBooks.selectAll().paginated(pagination, request("1")) }

        assertEquals(listOf("tie_books.id"), page.metadata.appliedSorts.map { it.field })
    }

    @Test
    fun `given fan-out join, when paged through, then every row is returned exactly once`() {
        val seen = pageThroughJoin(pageSize = 2)

        assertEquals((1..6).toList(), seen.sorted())
    }

    @Test
    fun `given fan-out join, when paginated, then both tables' keys are in the tie-breaker`() {
        val page = withDatabaseContext {
            joinedQuery().paginated(pagination, request("2", sorts = listOf("title,asc")))
        }

        assertEquals(
            listOf("tie_books.title", "tie_books.id", "tie_reviews.id"),
            page.metadata.appliedSorts.map { it.field }
        )
    }

    @Test
    fun `given grouped query, when paginated, then the grouping columns are the tie-breaker`() {
        val page = withDatabaseContext {
            TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                .select(TieBooks.id, TieReviews.id.count())
                .groupBy(TieBooks.id)
                .paginated(pagination, request("1"))
        }

        assertEquals(listOf("tie_books.id"), page.metadata.appliedSorts.map { it.field })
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
                .paginated(pagination, request("1"))
        }

        assertEquals(listOf("tie_books.title"), page.metadata.appliedSorts.map { it.field })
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
                .paginated(pagination, request("1"))
        }

        assertEquals(listOf("tie_books.id"), page.metadata.appliedSorts.map { it.field })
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
                .paginated(pagination, request("2"))
        }

        assertEquals(listOf("tie_reviews.id"), page.metadata.appliedSorts.map { it.field })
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
                .paginated(pagination, request("2"))
        }

        assertEquals(
            listOf("tie_books.id", "tie_reviews.rating"),
            page.metadata.appliedSorts.map { it.field }
        )
    }

    /**
     * Grouping by a key plus a column the key does not determine produces several groups per key,
     * so a tie-breaker of just the key repeats across rows. Paging on it used to walk past whole
     * groups.
     */
    @Test
    fun `given a query grouped by a key and a non-key column, when paged through, then every group is returned exactly once`() {
        val seen = mutableListOf<Pair<Int, Int>>()
        var cursor: String? = null

        do {
            val page = withDatabaseContext {
                TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                    .select(TieBooks.id, TieReviews.rating, TieReviews.id.count())
                    .groupBy(TieBooks.id, TieReviews.rating)
                    .paginated(pagination, request("2", cursor = cursor))
            }

            seen += page.items.map { it[TieBooks.id] to it[TieReviews.rating] }
            cursor = page.nextCursor
        } while (cursor != null)

        assertEquals(
            listOf(1 to 1, 1 to 2, 1 to 3, 2 to 4, 2 to 5, 2 to 6),
            seen.sortedWith(compareBy({ it.first }, { it.second }))
        )
    }

    // endregion

    // region explicit tie-breaker

    @Test
    fun `given explicit tie-breaker, when paginated, then it replaces the derived one`() {
        val page = withDatabaseContext {
            joinedQuery().paginated(pagination, request("2"), tieBreaker = listOf(TieReviews.id))
        }

        assertEquals(listOf("tie_reviews.id"), page.metadata.appliedSorts.map { it.field })
    }

    /**
     * The columns are passed in the reverse of the order they would be derived in, so that the
     * assertion can only pass if the given order is honoured rather than rebuilt from the registries.
     */
    @Test
    fun `given composite explicit tie-breaker, when paginated, then the columns keep the order they were given`() {
        val page = withDatabaseContext {
            joinedQuery().paginated(pagination, request("2"), tieBreaker = listOf(TieReviews.id, TieBooks.id))
        }

        assertEquals(
            listOf("tie_reviews.id", "tie_books.id"),
            page.metadata.appliedSorts.map { it.field }
        )
    }

    @Test
    fun `given composite explicit tie-breaker, when paged through, then every row is returned exactly once`() {
        val seen = pageThroughJoin(pageSize = 2, tieBreaker = listOf(TieReviews.id, TieBooks.id))

        assertEquals((1..6).toList(), seen.sorted())
    }

    @Test
    fun `given explicit tie-breaker on an EntityID column, when paginated, then it matches the unwrapped column`() {
        val page = withDatabaseContext {
            TieAuthors.selectAll().paginated(pagination, request("1"), tieBreaker = listOf(TieAuthors.id))
        }

        assertEquals(listOf("tie_authors.id"), page.metadata.appliedSorts.map { it.field })
    }

    @Test
    fun `given explicit tie-breaker on an unregistered column, when paginated, then throws`() {
        assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                joinedQuery().paginated(pagination, request("2"), tieBreaker = listOf(TieReviews.bookId))
            }
        }
    }

    @Test
    fun `given explicit tie-breaker, when joining a table without a registry, then it is accepted`() {
        val page = withDatabaseContext {
            TieBooks.join(TieTags, JoinType.INNER, TieBooks.id, TieTags.bookId)
                .selectAll()
                .paginated(pagination, listOf(TieBooks.registry), request("2"), tieBreaker = listOf(TieBooks.id))
        }

        assertEquals(listOf("tie_books.id"), page.metadata.appliedSorts.map { it.field })
    }

    // endregion

    // region rejected queries

    @Test
    fun `given a registry without a tie-breaker, when paginated, then throws instead of paging non-deterministically`() {
        assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieLedger.selectAll().paginated(pagination, request("2", sorts = listOf("category,asc")))
            }
        }
    }

    @Test
    fun `given a joined table without a registry, when paginated, then throws`() {
        assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieBooks.join(TieTags, JoinType.INNER, TieBooks.id, TieTags.bookId)
                    .selectAll()
                    .paginated(pagination, request("2"))
            }
        }
    }

    /**
     * Every grouping column is needed to identify a row, so an unregistered one cannot be skipped.
     * The message is asserted because several conditions here raise the same exception type.
     */
    @Test
    fun `given a query grouped by an unregistered column, when paginated, then throws`() {
        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieReviews.select(TieReviews.bookId, TieReviews.id.count())
                    .groupBy(TieReviews.bookId)
                    .paginated(pagination, request("1"))
            }
        }

        assertEquals(true, exception.message?.contains("groups by 'tie_reviews.book_id'"))
    }

    @Test
    fun `given a projection without the tie-breaker column, when paginated, then throws`() {
        assertFailsWith<InvalidSortException> {
            withDatabaseContext {
                TieBooks.select(TieBooks.title).paginated(pagination, request("2"))
            }
        }
    }

    // endregion

    private fun joinedQuery() =
        TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId).selectAll()

    private fun pageThroughJoin(pageSize: Int, tieBreaker: List<Column<*>>? = null): List<Int> {
        val seen = mutableListOf<Int>()
        var cursor: String? = null

        do {
            val page = withDatabaseContext {
                joinedQuery().paginated(
                    pagination,
                    request(pageSize.toString(), cursor = cursor, sorts = listOf("title,asc")),
                    tieBreaker = tieBreaker
                )
            }
            seen += page.items.map { it[TieReviews.id] }
            cursor = page.nextCursor
        } while (cursor != null)

        return seen
    }
}
