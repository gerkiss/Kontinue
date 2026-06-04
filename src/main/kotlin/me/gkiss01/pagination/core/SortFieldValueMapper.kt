package me.gkiss01.pagination.core

interface SortFieldValueMapper<T> {
    fun fromString(value: String?): T?
    fun toString(value: T?): String?
}