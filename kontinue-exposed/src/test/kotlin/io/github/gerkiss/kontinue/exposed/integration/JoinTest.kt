package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.suites.JoinHarness
import io.github.gerkiss.kontinue.core.suites.JoinRows
import io.github.gerkiss.kontinue.core.suites.JoinSuite
import io.github.gerkiss.kontinue.core.suites.PagedQuery
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.pagedQuery
import io.github.gerkiss.kontinue.exposed.helpers.supportsFullJoin
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.test.Test
import kotlin.test.assertEquals

private object JoinPublishers : Table("join_publishers"), SortableTable {
    val id = integer("id")
    val name = varchar("name", 50)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(name)
    }
}

private object JoinAuthors : Table("join_authors"), SortableTable {
    val id = integer("id")
    val name = varchar("name", 50)
    val publisherId = (integer("publisher_id") references JoinPublishers.id).nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(name)
        field(publisherId)
    }
}

private object JoinBooks : Table("join_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 50)
    val authorId = (integer("author_id") references JoinAuthors.id).nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
    }
}

private val CoAuthors = JoinAuthors.alias("co_authors")
private val AuthorRows = JoinAuthors.selectAll().alias("author_rows")

private class ExposedJoinHarness(private val database: Database) : JoinHarness {

    override val supportsFullJoin: Boolean = database.supportsFullJoin

    override fun create(rows: JoinRows) {
        transaction(database) {
            SchemaUtils.create(JoinPublishers, JoinAuthors, JoinBooks)

            rows.publishers.forEach { row ->
                JoinPublishers.insert {
                    it[JoinPublishers.id] = row.id
                    it[JoinPublishers.name] = row.name
                }
            }
            rows.authors.forEach { row ->
                JoinAuthors.insert {
                    it[JoinAuthors.id] = row.id
                    it[JoinAuthors.name] = row.name
                    it[JoinAuthors.publisherId] = row.publisherId
                }
            }
            rows.books.forEach { row ->
                JoinBooks.insert {
                    it[JoinBooks.id] = row.id
                    it[JoinBooks.title] = row.title
                    it[JoinBooks.authorId] = row.authorId
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(JoinBooks, JoinAuthors, JoinPublishers) }
    }

    override val innerJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { JoinBooks.join(JoinAuthors, JoinType.INNER, JoinBooks.authorId, JoinAuthors.id).selectAll() },
        row = { it[JoinBooks.id] }
    )

    override val crossJoin: PagedQuery<Pair<Int, Int>> = pagedQuery(
        database = database,
        query = { JoinBooks.join(JoinAuthors, JoinType.CROSS).selectAll() },
        row = { it[JoinBooks.id] to it[JoinAuthors.id] }
    )

    override val leftJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() },
        row = { it[JoinBooks.id] }
    )

    override val rightJoin: PagedQuery<Pair<Int?, Int?>> = pagedQuery(
        database = database,
        query = { JoinBooks.join(JoinAuthors, JoinType.RIGHT, JoinBooks.authorId, JoinAuthors.id).selectAll() },
        row = { it.getOrNull(JoinBooks.id) to it.getOrNull(JoinAuthors.id) }
    )

    override val fullJoin: PagedQuery<Pair<Int?, Int?>> = pagedQuery(
        database = database,
        query = { JoinBooks.join(JoinAuthors, JoinType.FULL, JoinBooks.authorId, JoinAuthors.id).selectAll() },
        row = { it.getOrNull(JoinBooks.id) to it.getOrNull(JoinAuthors.id) }
    )

    override val leftJoinToAlias: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { JoinBooks.join(CoAuthors, JoinType.LEFT, JoinBooks.authorId, CoAuthors[JoinAuthors.id]).selectAll() },
        row = { it[JoinBooks.id] }
    )

    override val leftJoinToSubquery: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { JoinBooks.join(AuthorRows, JoinType.LEFT, JoinBooks.authorId, AuthorRows[JoinAuthors.id]).selectAll() },
        row = { it[JoinBooks.id] }
    )

    override val leftJoinThenLeftJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = {
            JoinBooks
                .join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id)
                .join(JoinPublishers, JoinType.LEFT, JoinAuthors.publisherId, JoinPublishers.id)
                .selectAll()
        },
        row = { it[JoinBooks.id] }
    )

    override val leftJoinThenInnerJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = {
            JoinBooks
                .join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id)
                .join(JoinPublishers, JoinType.INNER, JoinAuthors.publisherId, JoinPublishers.id)
                .selectAll()
        },
        row = { it[JoinBooks.id] }
    )

    override val leftJoinToNestedInnerJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = {
            val publishedAuthors = JoinAuthors.join(JoinPublishers, JoinType.INNER, JoinAuthors.publisherId, JoinPublishers.id)
            JoinBooks.join(publishedAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll()
        },
        row = { it[JoinBooks.id] }
    )

    override val groupedLeftJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = {
            JoinBooks
                .join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id)
                .select(JoinBooks.id, JoinBooks.title, JoinAuthors.name)
                .groupBy(JoinBooks.id, JoinBooks.title, JoinAuthors.name)
        },
        row = { it[JoinBooks.id] }
    )
}

/** Also runs what only the Exposed `paginated` offers: the overloads that take the tables or the registries. */
class JoinTest : JoinSuite() {
    override val harness: JoinHarness = ExposedJoinHarness(TestDatabase.default)

    @Test
    fun `given a LEFT join, the tables passed in, author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val tables = listOf(JoinBooks, JoinAuthors)

        val ids = pageThrough(
            pagination = pagination,
            query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() },
            pageSize = 1,
            sorts = listOf("join_authors.name,asc"),
            paginate = { paginated(pagination, tables, it) },
            row = { it[JoinBooks.id] }
        )

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join, the registries passed in, author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val registries = listOf(JoinBooks.registry, JoinAuthors.registry)

        val ids = pageThrough(
            pagination = pagination,
            query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() },
            pageSize = 1,
            sorts = listOf("join_authors.name,asc"),
            paginate = { paginated(pagination, registries, it) },
            row = { it[JoinBooks.id] }
        )

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }
}

/** SQLite runs a FULL join, which H2 does not, and bounds the FAST predicate mode with a row value. */
class JoinSqliteTest : JoinSuite() {
    override val harness: JoinHarness = ExposedJoinHarness(TestDatabase.sqlite)
}
