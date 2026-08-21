package io.github.gerkiss.kontinue.demo.books.data

import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.map
import io.github.gerkiss.kontinue.demo.books.data.mappers.toBook
import io.github.gerkiss.kontinue.demo.books.data.mappers.toBookPair
import io.github.gerkiss.kontinue.demo.books.data.table.Authors
import io.github.gerkiss.kontinue.demo.books.data.table.Books
import io.github.gerkiss.kontinue.demo.books.data.table.Reviews
import io.github.gerkiss.kontinue.demo.books.domain.BookService
import io.github.gerkiss.kontinue.demo.books.domain.model.Book
import io.github.gerkiss.kontinue.demo.books.domain.model.BookPair
import io.github.gerkiss.kontinue.exposed.paginated
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.core.avg
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.andWhere
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.core.annotation.Single

@Single
class BookServiceImpl(
    private val pagination: Pagination
) : BookService {

    private val otherBooks = Books.alias("other_books")

    override fun getBooks(): List<Book> = transaction {
        val reviewCountExpr = Reviews.id.count()
        val avgRatingExpr = Reviews.rating.avg()

        booksQuery()
            .map { it.toBook(reviewCountExpr, avgRatingExpr) }
    }

    override fun getBooksPage(pageRequest: PageRequest): Page<Book> = transaction {
        val reviewCountExpr = Reviews.id.count()
        val avgRatingExpr = Reviews.rating.avg()

        booksQuery()
            .paginated(
                pagination = pagination,
                request = pageRequest
            )
            .map { it.toBook(reviewCountExpr, avgRatingExpr) }
    }

    override fun getSameAuthorPairs(): List<BookPair> = transaction {
        sameAuthorQuery().map { it.toBookPair(otherBooks) }
    }

    override fun getSameAuthorPairsPage(
        pageRequest: PageRequest,
        withAliasTieBreaker: Boolean
    ): Page<BookPair> = transaction {
        val query = sameAuthorQuery()
        val page = if (withAliasTieBreaker) {
            query.paginated(
                pagination = pagination,
                request = pageRequest,
                tieBreaker = listOf(Books.id, otherBooks[Books.id])
            )
        } else {
            query.paginated(
                pagination = pagination,
                request = pageRequest
            )
        }
        page.map { it.toBookPair(otherBooks) }
    }

    /**
     * Pairs every book with the author's other books, by joining the books table to an alias of
     * itself. An author with four books contributes twelve pairs, so [Books.id] repeats and cannot
     * order the result on its own.
     */
    private fun sameAuthorQuery(): Query =
        Books.join(otherBooks, JoinType.INNER, Books.authorId, otherBooks[Books.authorId])
            .select(
                Books.id,
                Books.title,
                Books.authorId,
                otherBooks[Books.id],
                otherBooks[Books.title]
            )
            .andWhere { Books.id neq otherBooks[Books.id] }

    private fun booksQuery(): Query {
        val reviewCountExpr = Reviews.id.count()
        val avgRatingExpr = Reviews.rating.avg()

        val join = Books
            .join(Authors, JoinType.INNER, Books.authorId, Authors.id)
            .join(Reviews, JoinType.LEFT, Books.id, Reviews.bookId)

        return join
            .select(
                Books.id,
                Books.title,
                Books.isbn,
                Books.publishedDate,
                Books.price,
                Books.pageCount,
                Books.authorId,
                Authors.name,
                reviewCountExpr,
                avgRatingExpr
            )
            .groupBy(
                Books.id,
                Books.title,
                Books.isbn,
                Books.publishedDate,
                Books.price,
                Books.pageCount,
                Books.authorId,
                Authors.name
            )
    }
}