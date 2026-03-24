package me.gkiss01.pagination.demo.books.data

import me.gkiss01.pagination.core.Page
import me.gkiss01.pagination.core.PageRequest
import me.gkiss01.pagination.core.Pagination
import me.gkiss01.pagination.core.map
import me.gkiss01.pagination.demo.books.data.mappers.toBook
import me.gkiss01.pagination.demo.books.data.table.Authors
import me.gkiss01.pagination.demo.books.data.table.Books
import me.gkiss01.pagination.demo.books.data.table.Reviews
import me.gkiss01.pagination.demo.books.domain.BookService
import me.gkiss01.pagination.demo.books.domain.model.Book
import me.gkiss01.pagination.exposed.paginated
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