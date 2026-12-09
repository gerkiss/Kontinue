package io.github.gerkiss.kontinue.exposed.integration

import io.github.gerkiss.kontinue.core.suites.CombinedJoinHarness
import io.github.gerkiss.kontinue.core.suites.CombinedJoinRows
import io.github.gerkiss.kontinue.core.suites.CombinedJoinSuite
import io.github.gerkiss.kontinue.core.suites.PagedQuery
import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.helpers.TestDatabase
import io.github.gerkiss.kontinue.exposed.helpers.pagedQuery
import io.github.gerkiss.kontinue.exposed.helpers.supportsFullJoin
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

private object CombinedAuthors : Table("combined_authors"), SortableTable {
    val id = integer("id")
    val name = varchar("name", 50)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(name)
    }
}

private object CombinedBooks : Table("combined_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 50)
    val authorId = (integer("author_id") references CombinedAuthors.id).nullable()
    val prequelId = integer("prequel_id").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
    }
}

private object CombinedReviews : Table("combined_reviews"), SortableTable {
    val id = integer("id")
    val bookId = integer("book_id") references CombinedBooks.id
    val rating = integer("rating")

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(rating)
    }
}

private val Sequels = CombinedBooks.alias("sequels")

private val BookRows = CombinedBooks
    .join(CombinedAuthors, JoinType.LEFT, CombinedBooks.authorId, CombinedAuthors.id)
    .select(CombinedBooks.id, CombinedBooks.title, CombinedAuthors.name)
    .alias("book_rows")

private val ReviewCounts = CombinedReviews
    .select(CombinedReviews.bookId, CombinedReviews.id.count())
    .groupBy(CombinedReviews.bookId)
    .alias("review_counts")

private class ExposedCombinedJoinHarness(private val database: Database) : CombinedJoinHarness {

    override val supportsFullJoin: Boolean = database.supportsFullJoin

    override fun create(rows: CombinedJoinRows) {
        transaction(database) {
            SchemaUtils.create(CombinedAuthors, CombinedBooks, CombinedReviews)

            rows.authors.forEach { row ->
                CombinedAuthors.insert {
                    it[CombinedAuthors.id] = row.id
                    it[CombinedAuthors.name] = row.name
                }
            }
            rows.books.forEach { row ->
                CombinedBooks.insert {
                    it[CombinedBooks.id] = row.id
                    it[CombinedBooks.title] = row.title
                    it[CombinedBooks.authorId] = row.authorId
                    it[CombinedBooks.prequelId] = row.prequelId
                }
            }
            rows.reviews.forEach { row ->
                CombinedReviews.insert {
                    it[CombinedReviews.id] = row.id
                    it[CombinedReviews.bookId] = row.bookId
                    it[CombinedReviews.rating] = row.rating
                }
            }
        }
    }

    override fun drop() {
        transaction(database) { SchemaUtils.drop(CombinedReviews, CombinedBooks, CombinedAuthors) }
    }

    override val leftSelfJoin: PagedQuery<Pair<Int, Int?>> = pagedQuery(
        database = database,
        query = { CombinedBooks.join(Sequels, JoinType.LEFT, CombinedBooks.id, Sequels[CombinedBooks.prequelId]).selectAll() },
        row = { it[CombinedBooks.id] to it.getOrNull(Sequels[CombinedBooks.id]) }
    )

    override val groupedLeftSelfJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = {
            CombinedBooks
                .join(Sequels, JoinType.LEFT, CombinedBooks.id, Sequels[CombinedBooks.prequelId])
                .select(CombinedBooks.id, CombinedBooks.title, Sequels[CombinedBooks.id].count())
                .groupBy(CombinedBooks.id, CombinedBooks.title)
        },
        row = { it[CombinedBooks.id] }
    )

    override val leftJoinGroupedByAuthor: PagedQuery<String?> = pagedQuery(
        database = database,
        query = {
            CombinedBooks
                .join(CombinedAuthors, JoinType.LEFT, CombinedBooks.authorId, CombinedAuthors.id)
                .select(CombinedAuthors.name, CombinedBooks.id.count())
                .groupBy(CombinedAuthors.name)
        },
        row = { it.getOrNull(CombinedAuthors.name) }
    )

    override val rightJoinGroupedByAuthor: PagedQuery<String?> = pagedQuery(
        database = database,
        query = {
            CombinedAuthors
                .join(CombinedBooks, JoinType.RIGHT, CombinedAuthors.id, CombinedBooks.authorId)
                .select(CombinedAuthors.name, CombinedBooks.id.count())
                .groupBy(CombinedAuthors.name)
        },
        row = { it.getOrNull(CombinedAuthors.name) }
    )

    override val fullJoinGroupedByAuthor: PagedQuery<String?> = pagedQuery(
        database = database,
        query = {
            CombinedBooks
                .join(CombinedAuthors, JoinType.FULL, CombinedBooks.authorId, CombinedAuthors.id)
                .select(CombinedAuthors.name, CombinedBooks.id.count())
                .groupBy(CombinedAuthors.name)
        },
        row = { it.getOrNull(CombinedAuthors.name) }
    )

    override val twoLeftJoinsGroupedByBook: PagedQuery<Int> = pagedQuery(
        database = database,
        query = {
            CombinedBooks
                .join(CombinedAuthors, JoinType.LEFT, CombinedBooks.authorId, CombinedAuthors.id)
                .join(CombinedReviews, JoinType.LEFT, CombinedBooks.id, CombinedReviews.bookId)
                .select(CombinedBooks.id, CombinedBooks.title, CombinedAuthors.name, CombinedReviews.id.count())
                .groupBy(CombinedBooks.id, CombinedBooks.title, CombinedAuthors.name)
        },
        row = { it[CombinedBooks.id] }
    )

    override val leftJoinToReviews: PagedQuery<Pair<Int, Int?>> = pagedQuery(
        database = database,
        query = { CombinedBooks.join(CombinedReviews, JoinType.LEFT, CombinedBooks.id, CombinedReviews.bookId).selectAll() },
        row = { it[CombinedBooks.id] to it.getOrNull(CombinedReviews.id) }
    )

    override val fromSubqueryOverLeftJoin: PagedQuery<Int> = pagedQuery(
        database = database,
        query = { BookRows.selectAll() },
        row = { it[BookRows[CombinedBooks.id]] }
    )

    override val leftJoinToGroupedSubquery: PagedQuery<Int> = pagedQuery(
        database = database,
        query = {
            CombinedBooks
                .join(ReviewCounts, JoinType.LEFT, CombinedBooks.id, ReviewCounts[CombinedReviews.bookId])
                .select(CombinedBooks.id, CombinedBooks.title, ReviewCounts[CombinedReviews.bookId])
        },
        row = { it[CombinedBooks.id] }
    )
}

class CombinedJoinTest : CombinedJoinSuite() {
    override val harness: CombinedJoinHarness = ExposedCombinedJoinHarness(TestDatabase.default)
}

/** SQLite runs a FULL join, which H2 does not, and bounds the FAST predicate mode with a row value. */
class CombinedJoinSqliteTest : CombinedJoinSuite() {
    override val harness: CombinedJoinHarness = ExposedCombinedJoinHarness(TestDatabase.sqlite)
}
