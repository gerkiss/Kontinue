package me.gkiss01.pagination.demo.books.domain

import me.gkiss01.pagination.core.Page
import me.gkiss01.pagination.core.PageRequest
import me.gkiss01.pagination.demo.books.domain.model.Book

interface BookService {
    fun getBooks(): List<Book>
    fun getBooksPage(pageRequest: PageRequest): Page<Book>
}