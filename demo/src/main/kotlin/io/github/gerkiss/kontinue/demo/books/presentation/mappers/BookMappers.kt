package io.github.gerkiss.kontinue.demo.books.presentation.mappers

import io.github.gerkiss.kontinue.demo.books.domain.model.Book
import io.github.gerkiss.kontinue.demo.books.presentation.dto.BookResponse

fun Book.toBookResponse() = BookResponse(
    id = id,
    title = title,
    isbn = isbn,
    publishedDate = publishedDate,
    price = price,
    pageCount = pageCount,
    authorId = authorId,
    authorName = authorName,
    reviewCount = reviewCount,
    avgRating = avgRating
)
