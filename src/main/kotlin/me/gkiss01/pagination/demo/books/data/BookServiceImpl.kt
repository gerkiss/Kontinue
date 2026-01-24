package me.gkiss01.pagination.demo.books.data

import me.gkiss01.pagination.demo.books.domain.BookService
import me.gkiss01.pagination.demo.books.domain.model.Book
import org.koin.core.annotation.Single

@Single
class BookServiceImpl : BookService {
    override fun getBooks(): List<Book> {
        return emptyList()
    }
}