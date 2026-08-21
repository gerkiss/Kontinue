package io.github.gerkiss.kontinue.demo.books.domain.model

/**
 * A book paired with another book by the same author, which comes from joining the books table to
 * an alias of itself. One book has as many pairs as its author has other books, so the join
 * multiplies rows and the book's own id is not enough to tell two pairs apart.
 */
data class BookPair(
    val bookId: Long,
    val bookTitle: String,
    val authorId: Long,
    val otherBookId: Long,
    val otherBookTitle: String
)
