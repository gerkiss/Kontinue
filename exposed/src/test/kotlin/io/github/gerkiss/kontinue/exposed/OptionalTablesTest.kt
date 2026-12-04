package io.github.gerkiss.kontinue.exposed

import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.Test
import kotlin.test.assertEquals

private object ShapeBooks : Table("shape_books") {
    val id = integer("id")
    val authorId = integer("author_id")
}

private object ShapeAuthors : Table("shape_authors") {
    val id = integer("id")
    val publisherId = integer("publisher_id")
}

private object ShapePublishers : Table("shape_publishers") {
    val id = integer("id")
}

/** Which tables a result row of a query can lack, for every shape of join. */
class OptionalTablesTest {

    // region single joins

    @Test
    fun `given a single table, when its optional tables are taken, then no table is optional`() {
        val query = ShapeBooks.selectAll()

        val tables = query.optionalTables()

        assertEquals(emptySet(), tables)
    }

    @Test
    fun `given an INNER join, when its optional tables are taken, then no table is optional`() {
        val query = ShapeBooks.join(ShapeAuthors, JoinType.INNER, ShapeBooks.authorId, ShapeAuthors.id).selectAll()

        val tables = query.optionalTables()

        assertEquals(emptySet(), tables)
    }

    @Test
    fun `given a CROSS join, when its optional tables are taken, then no table is optional`() {
        val query = ShapeBooks.join(ShapeAuthors, JoinType.CROSS).selectAll()

        val tables = query.optionalTables()

        assertEquals(emptySet(), tables)
    }

    @Test
    fun `given a LEFT join, when its optional tables are taken, then only the joined table is optional`() {
        val query = ShapeBooks.join(ShapeAuthors, JoinType.LEFT, ShapeBooks.authorId, ShapeAuthors.id).selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeAuthors), tables)
    }

    @Test
    fun `given a RIGHT join, when its optional tables are taken, then only the table joined to is optional`() {
        val query = ShapeBooks.join(ShapeAuthors, JoinType.RIGHT, ShapeBooks.authorId, ShapeAuthors.id).selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeBooks), tables)
    }

    @Test
    fun `given a FULL join, when its optional tables are taken, then both tables are optional`() {
        val query = ShapeBooks.join(ShapeAuthors, JoinType.FULL, ShapeBooks.authorId, ShapeAuthors.id).selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeBooks, ShapeAuthors), tables)
    }

    // endregion

    // region chained joins

    @Test
    fun `given a LEFT join followed by an INNER join, when its optional tables are taken, then only the LEFT joined table is optional`() {
        val query = ShapeBooks
            .join(ShapeAuthors, JoinType.LEFT, ShapeBooks.authorId, ShapeAuthors.id)
            .join(ShapePublishers, JoinType.INNER, ShapeAuthors.publisherId, ShapePublishers.id)
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeAuthors), tables)
    }

    @Test
    fun `given an INNER join followed by a LEFT join, when its optional tables are taken, then only the LEFT joined table is optional`() {
        val query = ShapeBooks
            .join(ShapeAuthors, JoinType.INNER, ShapeBooks.authorId, ShapeAuthors.id)
            .join(ShapePublishers, JoinType.LEFT, ShapeAuthors.publisherId, ShapePublishers.id)
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapePublishers), tables)
    }

    @Test
    fun `given an INNER join followed by a RIGHT join, when its optional tables are taken, then every table before the RIGHT join is optional`() {
        val query = ShapeBooks
            .join(ShapeAuthors, JoinType.INNER, ShapeBooks.authorId, ShapeAuthors.id)
            .join(ShapePublishers, JoinType.RIGHT, ShapeAuthors.publisherId, ShapePublishers.id)
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeBooks, ShapeAuthors), tables)
    }

    @Test
    fun `given an INNER join followed by a FULL join, when its optional tables are taken, then every table is optional`() {
        val query = ShapeBooks
            .join(ShapeAuthors, JoinType.INNER, ShapeBooks.authorId, ShapeAuthors.id)
            .join(ShapePublishers, JoinType.FULL, ShapeAuthors.publisherId, ShapePublishers.id)
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeBooks, ShapeAuthors, ShapePublishers), tables)
    }

    // endregion

    // region nested joins

    @Test
    fun `given a LEFT join to a nested INNER join, when its optional tables are taken, then every table of the nested join is optional`() {
        val publishedAuthors = ShapeAuthors
            .join(ShapePublishers, JoinType.INNER, ShapeAuthors.publisherId, ShapePublishers.id)
        val query = ShapeBooks.join(publishedAuthors, JoinType.LEFT, ShapeBooks.authorId, ShapeAuthors.id).selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeAuthors, ShapePublishers), tables)
    }

    @Test
    fun `given an INNER join to a nested LEFT join, when its optional tables are taken, then only the nested LEFT joined table is optional`() {
        val authorsWithPublishers = ShapeAuthors
            .join(ShapePublishers, JoinType.LEFT, ShapeAuthors.publisherId, ShapePublishers.id)
        val query = ShapeBooks
            .join(authorsWithPublishers, JoinType.INNER, ShapeBooks.authorId, ShapeAuthors.id)
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapePublishers), tables)
    }

    // endregion

    // region aliases and subqueries

    @Test
    fun `given a LEFT join to an alias, when its optional tables are taken, then the alias is optional and the table it aliases is not`() {
        val coAuthors = ShapeAuthors.alias("co_authors")
        val query = ShapeBooks
            .join(coAuthors, JoinType.LEFT, ShapeBooks.authorId, coAuthors[ShapeAuthors.id])
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(coAuthors), tables)
    }

    @Test
    fun `given a LEFT join to a subquery, when its optional tables are taken, then only the subquery's table under its alias is optional`() {
        val authorRows = ShapeAuthors.selectAll().alias("author_rows")
        val query = ShapeBooks
            .join(authorRows, JoinType.LEFT, ShapeBooks.authorId, authorRows[ShapeAuthors.id])
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeAuthors.alias("author_rows")), tables)
    }

    @Test
    fun `given a query selecting from a subquery over a LEFT join, when its optional tables are taken, then only the LEFT joined table under the subquery's alias is optional`() {
        val bookRows = ShapeBooks
            .join(ShapeAuthors, JoinType.LEFT, ShapeBooks.authorId, ShapeAuthors.id)
            .selectAll()
            .alias("book_rows")
        val query = bookRows.selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeAuthors.alias("book_rows")), tables)
    }

    @Test
    fun `given a subquery over a LEFT join INNER joined to another table, when its optional tables are taken, then only the LEFT joined table under the subquery's alias is optional`() {
        val bookRows = ShapeBooks
            .join(ShapeAuthors, JoinType.LEFT, ShapeBooks.authorId, ShapeAuthors.id)
            .selectAll()
            .alias("book_rows")
        val query = bookRows
            .join(ShapePublishers, JoinType.INNER, bookRows[ShapeAuthors.publisherId], ShapePublishers.id)
            .selectAll()

        val tables = query.optionalTables()

        assertEquals(setOf(ShapeAuthors.alias("book_rows")), tables)
    }

    // endregion
}
