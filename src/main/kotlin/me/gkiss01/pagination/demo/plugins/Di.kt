package me.gkiss01.pagination.demo.plugins

import io.ktor.server.application.*
import me.gkiss01.pagination.demo.di.DatabaseModule
import org.koin.ksp.generated.module
import org.koin.ktor.plugin.Koin

fun Application.configureDi() {
    install(Koin) {
        modules(
            DatabaseModule().module
        )
    }
}