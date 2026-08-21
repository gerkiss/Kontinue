package io.github.gerkiss.kontinue.demo.books.presentation.mappers

import io.github.gerkiss.kontinue.demo.books.domain.model.BookPair
import io.github.gerkiss.kontinue.demo.books.presentation.dto.BookPairResponse

fun BookPair.toBookPairResponse() = BookPairResponse(
    bookId = bookId,
    bookTitle = bookTitle,
    authorId = authorId,
    otherBookId = otherBookId,
    otherBookTitle = otherBookTitle
)
