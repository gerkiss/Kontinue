package io.github.gerkiss.kontinue.demo

import io.ktor.server.application.*
import io.ktor.server.netty.*
import io.github.gerkiss.kontinue.demo.plugins.*

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureDi()
    configureDatabase()
    configureRouting()
    configureMonitoring()
    configureContentNegotiation()
}