package me.gkiss01.pagination.demo

import io.ktor.server.application.*
import io.ktor.server.netty.*
import me.gkiss01.pagination.demo.plugins.configureContentNegotiation
import me.gkiss01.pagination.demo.plugins.configureDatabase
import me.gkiss01.pagination.demo.plugins.configureDi
import me.gkiss01.pagination.demo.plugins.configureRouting

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureDi()
    configureDatabase()
    configureRouting()
    configureContentNegotiation()
}