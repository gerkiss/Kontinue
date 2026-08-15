package io.github.gerkiss.kontinue.demo.plugins

import io.ktor.server.application.*
import io.github.gerkiss.kontinue.demo.di.AppModule
import io.github.gerkiss.kontinue.demo.di.DatabaseModule
import io.github.gerkiss.kontinue.demo.di.PaginationModule
import org.koin.ksp.generated.module
import org.koin.ktor.plugin.Koin

fun Application.configureDi() {
    install(Koin) {
        modules(
            AppModule().module,
            DatabaseModule().module,
            PaginationModule().module
        )
    }
}