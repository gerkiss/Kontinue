package me.gkiss01.pagination.demo.books.presentation

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import me.gkiss01.pagination.demo.books.domain.BookService
import me.gkiss01.pagination.demo.books.presentation.mappers.toBookResponse
import org.koin.ktor.ext.inject

fun Application.bookRoutes() {
    routing {
        listBooksRoute()
    }
}

fun Route.listBooksRoute() {
    val bookService by inject<BookService>()
    get("books") {
        val events = bookService.getBooks()
        call.respond(HttpStatusCode.OK, events.map { it.toBookResponse() })
    }
}