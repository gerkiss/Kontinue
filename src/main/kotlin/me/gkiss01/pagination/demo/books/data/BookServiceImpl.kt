package me.gkiss01.pagination.demo.books.data

import me.gkiss01.pagination.demo.books.data.mappers.toBook
import me.gkiss01.pagination.demo.books.data.table.Authors
import me.gkiss01.pagination.demo.books.data.table.Books
import me.gkiss01.pagination.demo.books.data.table.Reviews
import me.gkiss01.pagination.demo.books.domain.BookService
import me.gkiss01.pagination.demo.books.domain.model.Book
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.avg
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.jdbc.select
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.core.annotation.Single

@Single
class BookServiceImpl : BookService {
    override fun getBooks(): List<Book> = transaction {
        val reviewCountExpr = Reviews.id.count()
        val avgRatingExpr = Reviews.rating.avg()

        val join = Books
            .join(Authors, JoinType.INNER, Books.authorId, Authors.id)
            .join(Reviews, JoinType.LEFT, Books.id, Reviews.bookId)

        join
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
            .map { it.toBook(reviewCountExpr, avgRatingExpr) }
    }
}