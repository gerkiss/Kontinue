package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.NullableSortFieldPolicy
import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pageThrough
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.helpers.withSqliteContext
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.Query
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

/**
 * Paging over every kind of join end to end. Two of the five books have no author and one of the
 * three authors has no book, so the optional side of each outer join holds nulls in keys, names and
 * titles that are not declared nullable. Ann wrote two books, so sorting by the author leaves ties for
 * the tie-breaker. Pages hold one row, so every row but the last becomes the cursor of the next page.
 * H2 has no FULL join, so those tests run on SQLite. In the FAST predicate mode SQLite bounds the
 * page with a row value over every sort field and H2 with the first field alone, so a LEFT join in
 * that mode runs on SQLite as well.
 */
class JoinPagingTest {

    @BeforeTest
    fun setup() {
        withDatabaseContext { createTablesWithRows() }
        withSqliteContext { createTablesWithRows() }
    }

    @AfterTest
    fun teardown() {
        withDatabaseContext { SchemaUtils.drop(JoinBooks, JoinAuthors, JoinPublishers) }
        withSqliteContext { SchemaUtils.drop(JoinBooks, JoinAuthors, JoinPublishers) }
    }

    // region inner and cross join

    @Test
    fun `given an INNER join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = { JoinBooks.join(JoinAuthors, JoinType.INNER, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "title,asc")

        assertEquals(listOf(1, 3, 5), ids)
    }

    @Test
    fun `given an INNER join and author name ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = { JoinBooks.join(JoinAuthors, JoinType.INNER, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,asc")

        assertEquals(listOf(3, 5, 1), ids)
    }

    @Test
    fun `given a CROSS join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = { JoinBooks.join(JoinAuthors, JoinType.CROSS).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc")

        val expected = listOf(
            1 to 1, 1 to 2, 1 to 3,
            2 to 1, 2 to 2, 2 to 3,
            3 to 1, 3 to 2, 3 to 3,
            4 to 1, 4 to 2, 4 to 3,
            5 to 1, 5 to 2, 5 to 3
        )
        assertEquals(expected, ids)
    }

    // endregion

    // region left join

    @Test
    fun `given a LEFT join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "title,asc")

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,asc")

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,asc")

        assertEquals(listOf(2, 4, 3, 5, 1), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,desc")

        assertEquals(listOf(1, 5, 3, 4, 2), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,desc")

        assertEquals(listOf(4, 2, 1, 5, 3), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,asc")

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,asc")

        assertEquals(listOf(2, 4, 3, 5, 1), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,desc")

        assertEquals(listOf(1, 5, 3, 4, 2), ids)
    }

    @Test
    fun `given a LEFT join, author name descending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,desc")

        assertEquals(listOf(4, 2, 1, 5, 3), ids)
    }

    // endregion

    // region right join

    @Test
    fun `given a RIGHT join and author name ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = { JoinBooks.join(JoinAuthors, JoinType.RIGHT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "join_authors.name,asc")

        assertEquals(listOf(3 to 1, 5 to 1, 1 to 2, null to 3), ids)
    }

    @Test
    fun `given a RIGHT join and author name descending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = { JoinBooks.join(JoinAuthors, JoinType.RIGHT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "join_authors.name,desc")

        assertEquals(listOf(null to 3, 1 to 2, 5 to 1, 3 to 1), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_LAST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.RIGHT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc")

        assertEquals(listOf(1 to 2, 3 to 1, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.RIGHT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc")

        assertEquals(listOf(null to 3, 1 to 2, 3 to 1, 5 to 1), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_LAST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.RIGHT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc")

        assertEquals(listOf(1 to 2, 3 to 1, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a RIGHT join, title ascending, NULLS_FIRST and the FAST predicate mode, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.RIGHT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc")

        assertEquals(listOf(null to 3, 1 to 2, 3 to 1, 5 to 1), ids)
    }

    // endregion

    // region full join, on SQLite

    @Test
    fun `given a FULL join, title ascending, NULLS_LAST and the NORMAL predicate mode, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.FULL, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a FULL join, title ascending, NULLS_FIRST and the NORMAL predicate mode, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.NORMAL
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.FULL, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(null to 3, 1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1), ids)
    }

    @Test
    fun `given a FULL join, author name ascending and NULLS_LAST, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.FULL, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "join_authors.name,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(3 to 1, 5 to 1, 1 to 2, null to 3, 2 to null, 4 to null), ids)
    }

    @Test
    fun `given a FULL join, author name ascending and NULLS_FIRST, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.FULL, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "join_authors.name,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(2 to null, 4 to null, 3 to 1, 5 to 1, 1 to 2, null to 3), ids)
    }

    @Test
    fun `given a FULL join, title ascending, NULLS_LAST and the FAST predicate mode, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.FULL, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1, null to 3), ids)
    }

    @Test
    fun `given a FULL join, title ascending, NULLS_FIRST and the FAST predicate mode, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.FULL, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookAndAuthorIds(pagination, query, "title,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(null to 3, 1 to 2, 2 to null, 3 to 1, 4 to null, 5 to 1), ids)
    }

    // endregion

    // region join shapes

    @Test
    fun `given a LEFT join to an alias, its author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val coAuthors = JoinAuthors.alias("co_authors")
        val query = { JoinBooks.join(coAuthors, JoinType.LEFT, JoinBooks.authorId, coAuthors[JoinAuthors.id]).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "co_authors.name,asc")

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join to a subquery, its author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val authorRows = JoinAuthors.selectAll().alias("author_rows")
        val query = { JoinBooks.join(authorRows, JoinType.LEFT, JoinBooks.authorId, authorRows[JoinAuthors.id]).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "author_rows.name,asc")

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join followed by another LEFT join, publisher name ascending and NULLS_FIRST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
        }
        val pagination = Pagination(config)
        val query = {
            JoinBooks
                .join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id)
                .join(JoinPublishers, JoinType.LEFT, JoinAuthors.publisherId, JoinPublishers.id)
                .selectAll()
        }

        val ids = pageThroughBookIds(pagination, query, "join_publishers.name,asc")

        assertEquals(listOf(1, 2, 4, 3, 5), ids)
    }

    @Test
    fun `given a LEFT join followed by an INNER join and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = {
            JoinBooks
                .join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id)
                .join(JoinPublishers, JoinType.INNER, JoinAuthors.publisherId, JoinPublishers.id)
                .selectAll()
        }

        val ids = pageThroughBookIds(pagination, query, "title,asc")

        assertEquals(listOf(3, 5), ids)
    }

    /** Bob has no publisher, so the nested INNER join drops him and his book is left without an author. */
    @Test
    fun `given a LEFT join to a nested INNER join, author name descending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val publishedAuthors = JoinAuthors
            .join(JoinPublishers, JoinType.INNER, JoinAuthors.publisherId, JoinPublishers.id)
        val query = { JoinBooks.join(publishedAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,desc")

        assertEquals(listOf(5, 3, 4, 2, 1), ids)
    }

    @Test
    fun `given a grouped LEFT join and title ascending, when paged through, then every group is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = {
            JoinBooks
                .join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id)
                .select(JoinBooks.id, JoinBooks.title, JoinAuthors.name)
                .groupBy(JoinBooks.id, JoinBooks.title, JoinAuthors.name)
        }

        val ids = pageThroughBookIds(pagination, query, "title,asc")

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    // endregion

    // region FAST predicate mode on SQLite

    @Test
    fun `given a LEFT join, title ascending and the FAST predicate mode, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig { predicateMode = PredicateMode.FAST }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "title,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    @Test
    fun `given a LEFT join, author name ascending, NULLS_FIRST and the FAST predicate mode, when paged through on SQLite, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_FIRST
            predicateMode = PredicateMode.FAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,asc", database = TestDatabase.sqlite)

        assertEquals(listOf(2, 4, 3, 5, 1), ids)
    }

    // endregion

    // region declared nullable column on the optional side

    /** Bob's publisher is null in his row, while the books without an author get a null from the join. */
    @Test
    fun `given a LEFT join, the author's nullable publisher id descending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.publisher_id,desc")

        assertEquals(listOf(5, 3, 4, 2, 1), ids)
    }

    // endregion

    // region arguments passed to paginated

    @Test
    fun `given a LEFT join, the tables passed in, author name ascending and NULLS_LAST, when paged through, then every row is visited once in order`() {
        val config = paginationConfig {
            nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW
            nullSortOrder = NullSortOrder.NULLS_LAST
        }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }
        val tables = listOf(JoinBooks, JoinAuthors)

        val ids = pageThroughBookIds(
            pagination,
            query,
            "join_authors.name,asc",
            paginate = { paginated(pagination, tables, it) }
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
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }
        val registries = listOf(JoinBooks.registry, JoinAuthors.registry)

        val ids = pageThroughBookIds(
            pagination,
            query,
            "join_authors.name,asc",
            paginate = { paginated(pagination, registries, it) }
        )

        assertEquals(listOf(3, 5, 1, 2, 4), ids)
    }

    @Test
    fun `given a LEFT join, a tie-breaker passed in with the author's key and title ascending, when paged through, then every row is visited once in order`() {
        val pagination = Pagination(paginationConfig())
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }
        val tieBreaker = listOf(JoinBooks.id, JoinAuthors.id)

        val ids = pageThroughBookIds(pagination, query, "title,asc", tieBreaker = tieBreaker)

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    // endregion

    // region nullable sort field policy

    @Test
    fun `given a LEFT join and the ERROR nullable sort field policy, when paginated by author name, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val query = JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll()
        val request = pagination.request(pageSize = "1", sorts = listOf("join_authors.name,asc"))

        val exception = assertFailsWith<InvalidSortException> {
            withDatabaseContext { query.paginated(pagination, request) }
        }

        assertContains(exception.message.orEmpty(), "join_authors.name")
    }

    @Test
    fun `given a LEFT join, the ERROR nullable sort field policy and title ascending, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.LEFT, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "title,asc")

        assertEquals(listOf(1, 2, 3, 4, 5), ids)
    }

    @Test
    fun `given an INNER join, the ERROR nullable sort field policy and author name ascending, when paged through, then every row is visited once in order`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }
        val pagination = Pagination(config)
        val query = { JoinBooks.join(JoinAuthors, JoinType.INNER, JoinBooks.authorId, JoinAuthors.id).selectAll() }

        val ids = pageThroughBookIds(pagination, query, "join_authors.name,asc")

        assertEquals(listOf(3, 5, 1), ids)
    }

    // endregion

    private fun pageThroughBookIds(
        pagination: Pagination,
        query: () -> Query,
        vararg sorts: String,
        tieBreaker: List<Column<*>>? = null,
        database: Database = TestDatabase.default,
        paginate: Query.(PageRequest) -> Page<ResultRow> = { paginated(pagination, it, tieBreaker = tieBreaker) }
    ): List<Int> = pageThrough(
        pagination,
        query = query,
        pageSize = 1,
        sorts = sorts.toList(),
        tieBreaker = tieBreaker,
        database = database,
        paginate = paginate
    ) { it[JoinBooks.id] }

    private fun pageThroughBookAndAuthorIds(
        pagination: Pagination,
        query: () -> Query,
        vararg sorts: String,
        database: Database = TestDatabase.default
    ): List<Pair<Int?, Int?>> = pageThrough(
        pagination,
        query = query,
        pageSize = 1,
        sorts = sorts.toList(),
        database = database
    ) { it.getOrNull(JoinBooks.id) to it.getOrNull(JoinAuthors.id) }

    private fun createTablesWithRows() {
        SchemaUtils.create(JoinPublishers, JoinAuthors, JoinBooks)

        insertPublisher(1, "Orbit")
        insertPublisher(2, "Quill")

        insertAuthor(1, "Ann", publisherId = 1)
        insertAuthor(2, "Bob", publisherId = null)
        insertAuthor(3, "Cid", publisherId = 2)

        insertBook(1, "Alpha", authorId = 2)
        insertBook(2, "Bravo", authorId = null)
        insertBook(3, "Charlie", authorId = 1)
        insertBook(4, "Delta", authorId = null)
        insertBook(5, "Echo", authorId = 1)
    }

    private fun insertPublisher(id: Int, name: String) {
        JoinPublishers.insert {
            it[JoinPublishers.id] = id
            it[JoinPublishers.name] = name
        }
    }

    private fun insertAuthor(id: Int, name: String, publisherId: Int?) {
        JoinAuthors.insert {
            it[JoinAuthors.id] = id
            it[JoinAuthors.name] = name
            it[JoinAuthors.publisherId] = publisherId
        }
    }

    private fun insertBook(id: Int, title: String, authorId: Int?) {
        JoinBooks.insert {
            it[JoinBooks.id] = id
            it[JoinBooks.title] = title
            it[JoinBooks.authorId] = authorId
        }
    }
}
