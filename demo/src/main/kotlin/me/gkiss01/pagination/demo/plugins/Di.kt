package me.gkiss01.pagination.demo.plugins

import io.ktor.server.application.*
import me.gkiss01.pagination.demo.di.AppModule
import me.gkiss01.pagination.demo.di.DatabaseModule
import me.gkiss01.pagination.demo.di.PaginationModule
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