package io.github.gerkiss.kontinue.core

public data class RawPageRequest(
    val pageSize: String?,
    val cursor: String?,
    val sorts: List<String>
)