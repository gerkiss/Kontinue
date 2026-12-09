package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.sqlSentBy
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
import kotlin.test.assertFalse

private object QueryBooks : Table("query_books"), SortableTable {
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
 * What only the Exposed `paginated` shows: the SQL each predicate mode sends, and the overload that
 * takes registries instead of reading them from the query. The behaviour every adapter shares is
 * [io.github.gerkiss.kontinue.core.suites.PageContractSuite], run by `PageContractTest`.
 */
class QueryExtTest {

    @BeforeTest
    fun setup() {
        withDatabaseContext {
            SchemaUtils.create(QueryBooks)

            QueryBooks.insert {
                it[id] = 1
                it[title] = "Alpha"
                it[score] = 9.0
            }
            QueryBooks.insert {
                it[id] = 2
                it[title] = "Bravo"
                it[score] = 7.0
            }
            QueryBooks.insert {
                it[id] = 3
                it[title] = "Charlie"
                it[score] = null
            }
            QueryBooks.insert {
                it[id] = 4
                it[title] = "Delta"
                it[score] = 8.0
            }
            QueryBooks.insert {
                it[id] = 5
                it[title] = "Echo"
                it[score] = null
            }
        }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext {
            SchemaUtils.drop(QueryBooks)
        }
    }

    // region predicate mode

    @Test
    fun `given a cursor and the NORMAL predicate mode, when the next page is fetched, then the query carries no bound`() {
        val config = paginationConfig { predicateMode = PredicateMode.NORMAL }
        val pagination = Pagination(config)
        val sorts = listOf("title,asc")
        val firstRequest = pagination.request(pageSize = "2", sorts = sorts)
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        val nextRequest = pagination.request(pageSize = "2", cursor = firstPage.nextCursor, sorts = sorts)

        val sql = sqlSentBy { QueryBooks.selectAll().paginated(pagination, nextRequest) }

        assertFalse(sql.contains(">="))
    }

    @Test
    fun `given a cursor and the FAST predicate mode, when the next page is fetched, then the query carries a bound at the cursor`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)
        val sorts = listOf("title,asc")
        val firstRequest = pagination.request(pageSize = "2", sorts = sorts)
        val firstPage = withDatabaseContext { QueryBooks.selectAll().paginated(pagination, firstRequest) }
        val nextRequest = pagination.request(pageSize = "2", cursor = firstPage.nextCursor, sorts = sorts)

        val sql = sqlSentBy { QueryBooks.selectAll().paginated(pagination, nextRequest) }

        assertContains(sql, Regex(""">= \(?'Bravo'"""))
    }

    // endregion

    // region explicit registries

    /**
     * The registry exposes the column under a name the table's own registry does not know, so the
     * page can only come back if the given registries are what resolved the sort.
     */
    @Test
    fun `given registries passed instead of tables, when paginated, then they resolve the requested sorts`() {
        val pagination = Pagination(paginationConfig())
        val registry = QueryBooks.sortFieldRegistry {
            field(QueryBooks.title, name = "caption")
            tieBreaker(QueryBooks.id)
        }
        val request = pagination.request(pageSize = "2", sorts = listOf("caption,desc"))

        val page = withDatabaseContext {
            QueryBooks.selectAll().paginated(pagination, listOf(registry), request)
        }
        val titles = page.items.map { it[QueryBooks.title] }

        assertEquals(listOf("Echo", "Delta"), titles)
    }

    // endregion
}
