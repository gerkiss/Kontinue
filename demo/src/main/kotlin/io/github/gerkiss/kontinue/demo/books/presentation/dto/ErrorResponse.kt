package io.github.gerkiss.kontinue.demo.books.presentation.dto

import kotlinx.serialization.Serializable

@Serializable
data class ErrorResponse(
    val error: String
)
