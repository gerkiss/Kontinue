package me.gkiss01.pagination.demo.books.domain.model

import kotlinx.datetime.LocalDate

data class Book(
    val id: Long,
    val title: String,
    val isbn: String,
    val publishedDate: LocalDate,
    val price: Double? = null,
    val pageCount: Int,
    val authorId: Long,
    val authorName: String,
    val reviewCount: Int = 0,
    val averageRating: Double = 0.0
)