package me.gkiss01.pagination.demo.plugins

import io.ktor.server.application.*
import me.gkiss01.pagination.demo.books.presentation.bookRoutes

fun Application.configureRouting() {
    bookRoutes()
}