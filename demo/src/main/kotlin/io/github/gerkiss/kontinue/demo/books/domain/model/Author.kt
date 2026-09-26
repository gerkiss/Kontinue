package io.github.gerkiss.kontinue.demo.books.domain.model

import kotlinx.datetime.LocalDate

data class Author(
    val id: Long,
    val name: String,
    val country: String,
    val birthDate: LocalDate,
    val rating: Double,
    val bookCount: Int = 0
)
