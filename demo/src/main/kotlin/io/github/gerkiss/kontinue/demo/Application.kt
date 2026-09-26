package io.github.gerkiss.kontinue.demo

import io.github.gerkiss.kontinue.demo.plugins.configureContentNegotiation
import io.github.gerkiss.kontinue.demo.plugins.configureDatabase
import io.github.gerkiss.kontinue.demo.plugins.configureDi
import io.github.gerkiss.kontinue.demo.plugins.configureMonitoring
import io.github.gerkiss.kontinue.demo.plugins.configureRouting
import io.github.gerkiss.kontinue.demo.plugins.configureStatusPages
import io.ktor.server.application.Application
import io.ktor.server.netty.EngineMain

fun main(args: Array<String>) {
    EngineMain.main(args)
}

fun Application.module() {
    configureDi()
    configureDatabase()
    configureRouting()
    configureMonitoring()
    configureContentNegotiation()
    configureStatusPages()
}
