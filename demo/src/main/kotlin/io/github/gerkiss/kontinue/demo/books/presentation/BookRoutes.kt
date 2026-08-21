package io.github.gerkiss.kontinue.demo.books.presentation

import io.ktor.http.*
import io.ktor.server.application.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationException
import io.github.gerkiss.kontinue.demo.books.domain.BookService
import io.github.gerkiss.kontinue.demo.books.presentation.mappers.toBookPairResponse
import io.github.gerkiss.kontinue.demo.books.presentation.mappers.toBookResponse
import io.github.gerkiss.kontinue.demo.books.presentation.mappers.toPageResponse
import io.github.gerkiss.kontinue.ktor.pageRequest
import org.koin.ktor.ext.inject

fun Application.bookRoutes() {
    routing {
        getBooksRoute()
        getBooksPageRoute()
        getSameAuthorPairsRoute()
        getSameAuthorPairsPageRoute()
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

fun Route.getSameAuthorPairsRoute() {
    val bookService by inject<BookService>()
    get("books/same-author/all") {
        val pairs = bookService.getSameAuthorPairs()
        call.respond(HttpStatusCode.OK, pairs.map { it.toBookPairResponse() })
    }
}

fun Route.getSameAuthorPairsPageRoute() {
    val bookService by inject<BookService>()
    val pagination by inject<Pagination>()
    get("books/same-author/page") {
        val withAliasTieBreaker = call.request.queryParameters["tieBreaker"] == "alias"
        try {
            val pageRequest = call.pageRequest(pagination)
            val pairs = bookService.getSameAuthorPairsPage(pageRequest, withAliasTieBreaker)
            call.respond(HttpStatusCode.OK, pairs.toPageResponse { it.toBookPairResponse() })
        } catch (exception: PaginationException) {
            call.respond(HttpStatusCode.BadRequest, mapOf("error" to exception.message.orEmpty()))
        }
    }
}