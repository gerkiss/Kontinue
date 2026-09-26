package io.github.gerkiss.kontinue.demo.books.domain.model

import kotlinx.datetime.LocalDateTime

data class Review(
    val id: Long,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val createdAt: LocalDateTime,
    val bookId: Long,
    val bookTitle: String
)
