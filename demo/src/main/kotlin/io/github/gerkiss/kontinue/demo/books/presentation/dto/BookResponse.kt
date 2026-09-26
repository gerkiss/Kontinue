package io.github.gerkiss.kontinue.demo.books.presentation.dto

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class BookResponse(
    val id: Long,
    val title: String,
    val isbn: String,
    val publishedDate: LocalDate,
    val price: Double?,
    val pageCount: Int,
    val authorId: Long,
    val authorName: String,
    val reviewCount: Int,
    val avgRating: Double?
)
