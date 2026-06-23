package me.gkiss01.pagination.core

public interface SortFieldValueMapper<T> {
    public fun fromString(value: String?): T?
    public fun toString(value: T?): String?
}