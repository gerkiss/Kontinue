package io.github.gerkiss.kontinue.demo.books.data.mappers

import io.github.gerkiss.kontinue.demo.books.data.table.Books
import io.github.gerkiss.kontinue.demo.books.domain.model.BookPair
import org.jetbrains.exposed.v1.core.Alias
import org.jetbrains.exposed.v1.core.ResultRow

fun ResultRow.toBookPair(other: Alias<Books>): BookPair = BookPair(
    bookId = this[Books.id].value,
    bookTitle = this[Books.title],
    authorId = this[Books.authorId].value,
    otherBookId = this[other[Books.id]].value,
    otherBookTitle = this[other[Books.title]]
)
