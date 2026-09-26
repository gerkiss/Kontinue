package io.github.gerkiss.kontinue.demo.plugins

import io.github.gerkiss.kontinue.demo.books.presentation.bookRoutes
import io.ktor.server.application.Application

fun Application.configureRouting() {
    bookRoutes()
}
