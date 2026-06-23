package me.gkiss01.pagination.core

public data class RawPageRequest(
    val pageSize: String?,
    val cursor: String?,
    val sorts: List<String>
)