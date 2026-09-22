package io.github.gerkiss.kontinue.core

/**
 * A request this library could not serve because of what the client asked for.
 *
 * These are separate from the [IllegalArgumentException]s raised while a configuration, a registry
 * or a tie-breaker is declared: those report a mistake in the application's own setup, while these
 * report a mistake in an incoming request. Catching this type is how a caller turns the latter into
 * a client error without swallowing the former.
 */
public open class PaginationException(message: String) : RuntimeException(message)

public class InvalidCursorException(message: String) : PaginationException(message)
public class InvalidSortException(message: String) : PaginationException(message)
public class InvalidPageSizeException(message: String) : PaginationException(message)
