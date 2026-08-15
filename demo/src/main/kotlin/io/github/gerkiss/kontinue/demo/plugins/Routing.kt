package io.github.gerkiss.kontinue.demo.plugins

import io.ktor.server.application.*
import io.github.gerkiss.kontinue.demo.books.presentation.bookRoutes

fun Application.configureRouting() {
    bookRoutes()
}