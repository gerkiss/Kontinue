package io.github.gerkiss.kontinue.demo.books.presentation

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.demo.books.domain.BookService
import io.github.gerkiss.kontinue.demo.books.presentation.mappers.toBookResponse
import io.github.gerkiss.kontinue.demo.books.presentation.mappers.toPageResponse
import io.github.gerkiss.kontinue.ktor.pageRequest
import org.koin.ktor.ext.inject

fun Application.bookRoutes() {
    routing {
        getBooksRoute()
        getBooksPageRoute()
    }
}

fun Route.getBooksRoute() {
    val bookService by inject<BookService>()
    get("books/all") {
        val events = bookService.getBooks()
        call.respond(HttpStatusCode.OK, events.map { it.toBookResponse() })
    }
}

fun Route.getBooksPageRoute() {
    val bookService by inject<BookService>()
    val pagination by inject<Pagination>()
    get("books/page") {
        val pageRequest = call.pageRequest(pagination)
        val events = bookService.getBooksPage(pageRequest)
        call.respond(HttpStatusCode.OK, events.toPageResponse { it.toBookResponse() })
    }
}