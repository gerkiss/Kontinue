package io.github.gerkiss.kontinue.demo.plugins

import io.github.gerkiss.kontinue.demo.books.data.TestDataLoader
import io.github.gerkiss.kontinue.demo.books.data.table.Authors
import io.github.gerkiss.kontinue.demo.books.data.table.Books
import io.github.gerkiss.kontinue.demo.books.data.table.Reviews
import io.ktor.server.application.Application
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.koin.ktor.ext.inject

fun Application.configureDatabase() {
    val database by inject<Database>()
    TransactionManager.defaultDatabase = database

    transaction {
        SchemaUtils.create(Books, Authors, Reviews)
    }

    TestDataLoader.loadData()
}
