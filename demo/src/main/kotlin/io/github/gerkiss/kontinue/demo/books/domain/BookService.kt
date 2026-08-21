package io.github.gerkiss.kontinue.demo.books.domain

import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.demo.books.domain.model.Book
import io.github.gerkiss.kontinue.demo.books.domain.model.BookPair

interface BookService {
    fun getBooks(): List<Book>
    fun getBooksPage(pageRequest: PageRequest): Page<Book>
    fun getSameAuthorPairs(): List<BookPair>
    fun getSameAuthorPairsPage(pageRequest: PageRequest, withAliasTieBreaker: Boolean): Page<BookPair>
}