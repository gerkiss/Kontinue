package io.github.gerkiss.kontinue.demo.books.data

import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object TestDataLoader {

    private val sqlFiles = listOf(
        "test-data/01-authors.sql",
        "test-data/02-books.sql",
        "test-data/03-reviews.sql"
    )

    fun loadData() {
        transaction {
            sqlFiles.forEach { path ->
                readResource(path).also(::exec)
            }
        }
    }

    private fun readResource(path: String): String {
        return this::class.java.classLoader
            .getResourceAsStream(path)
            ?.bufferedReader()
            ?.use { it.readText() }
            ?: error("SQL resource not found: $path")
    }
}