package me.gkiss01.pagination.demo.books.presentation.mappers

import me.gkiss01.pagination.demo.books.domain.model.Book
import me.gkiss01.pagination.demo.books.presentation.dto.BookResponse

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
    averageRating = averageRating
)