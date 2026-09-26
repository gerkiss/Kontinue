package io.github.gerkiss.kontinue.demo.plugins

import io.github.gerkiss.kontinue.core.PaginationException
import io.github.gerkiss.kontinue.demo.books.presentation.dto.ErrorResponse
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond

/**
 * A pagination failure says the request could not be served, so it comes back as a 400 carrying
 * the reason rather than as a 500 that tells the client nothing.
 */
fun Application.configureStatusPages() {
    install(StatusPages) {
        exception<PaginationException> { call, cause ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(error = cause.message ?: "The page request could not be served.")
            )
        }
    }
}
