package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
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
    fun `given grouped query, when paginated, then the tie-breaker is limited to the grouping columns`() {
        val page = withDatabaseContext {
            TieBooks.join(TieReviews, JoinType.INNER, TieBooks.id, TieReviews.bookId)
                .select(TieBooks.id, TieReviews.id.count())
                .groupBy(TieBooks.id)
                .paginated(pagination, request("1"))
        }

        assertEquals(listOf("tie_books.id"), page.metadata.appliedSorts.map { it.field })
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

    private fun pageThroughJoin(pageSize: Int): List<Int> {
        val seen = mutableListOf<Int>()
        var cursor: String? = null

        do {
            val page = withDatabaseContext {
                joinedQuery().paginated(
                    pagination,
                    request(pageSize.toString(), cursor = cursor, sorts = listOf("title,asc"))
                )
            }
            seen += page.items.map { it[TieReviews.id] }
            cursor = page.nextCursor
        } while (cursor != null)

        return seen
    }
}
