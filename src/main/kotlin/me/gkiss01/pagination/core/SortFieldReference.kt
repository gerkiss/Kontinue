package me.gkiss01.pagination.core

interface SortFieldReference<T : Comparable<T>> {
    val isNullable: Boolean
}