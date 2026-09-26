package io.github.gerkiss.kontinue.demo.plugins

import io.ktor.server.application.Application
import io.ktor.server.application.install
import org.koin.core.annotation.KoinApplication
import org.koin.ktor.plugin.Koin
import org.koin.plugin.module.dsl.withConfiguration

@KoinApplication
object KoinUserApplication

fun Application.configureDi() {
    install(Koin) {
        withConfiguration<KoinUserApplication>()
    }
}
