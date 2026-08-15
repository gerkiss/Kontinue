package io.github.gerkiss.kontinue.demo.books.data

import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.map
import io.github.gerkiss.kontinue.demo.books.data.mappers.toBook
import io.github.gerkiss.kontinue.demo.books.data.table.Authors
import io.github.gerkiss.kontinue.demo.books.data.table.Books
import io.github.gerkiss.kontinue.demo.books.data.table.Reviews
import io.github.gerkiss.kontinue.demo.books.domain.BookService
import io.github.gerkiss.kontinue.demo.books.domain.model.Book
import io.github.gerkiss.kontinue.exposed.paginated
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.avg
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.core.annotation.Single

@Single
class BookServiceImpl(
    private val pagination: Pagination
) : BookService {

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