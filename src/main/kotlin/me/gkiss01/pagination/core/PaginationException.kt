package me.gkiss01.pagination.core

open class PaginationException(message: String) : IllegalArgumentException(message)

class InvalidCursorException(message: String) : PaginationException(message)
class InvalidSortException(message: String) : PaginationException(message)
class InvalidPageSizeException(message: String) : PaginationException(message)