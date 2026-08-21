package io.github.gerkiss.kontinue.demo.books.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class BookPairResponse(
    val bookId: Long,
    val bookTitle: String,
    val authorId: Long,
    val otherBookId: Long,
    val otherBookTitle: String
)
