package io.github.gerkiss.kontinue.demo.books.data.mappers

import io.github.gerkiss.kontinue.demo.books.data.table.Authors
import io.github.gerkiss.kontinue.demo.books.data.table.Books
import io.github.gerkiss.kontinue.demo.books.domain.model.Book
import org.jetbrains.exposed.v1.core.Avg
import org.jetbrains.exposed.v1.core.Count
import org.jetbrains.exposed.v1.core.ResultRow

fun ResultRow.toBook(
    reviewCountExpr: Count,
    avgRatingExpr: Avg<Int, Int>
): Book {
    val reviewCount = this[reviewCountExpr].toInt()
    val avgRating = this[avgRatingExpr]?.toDouble()

    return Book(
        id = this[Books.id].value,
        title = this[Books.title],
        isbn = this[Books.isbn],
        publishedDate = this[Books.publishedDate],
        price = this[Books.price],
        pageCount = this[Books.pageCount],
        authorId = this[Books.authorId].value,
        authorName = this[Authors.name],
        reviewCount = reviewCount,
        avgRating = avgRating
    )
}
