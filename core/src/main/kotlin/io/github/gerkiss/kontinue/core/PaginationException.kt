package io.github.gerkiss.kontinue.core

public open class PaginationException(message: String) : IllegalArgumentException(message)

public class InvalidCursorException(message: String) : PaginationException(message)
public class InvalidSortException(message: String) : PaginationException(message)
public class InvalidPageSizeException(message: String) : PaginationException(message)