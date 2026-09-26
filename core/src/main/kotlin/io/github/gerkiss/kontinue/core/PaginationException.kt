package io.github.gerkiss.kontinue.core

/**
 * A page this library could not serve.
 *
 * These are separate from the [IllegalArgumentException]s raised while a configuration or a
 * registry is declared. Those report a mistake in the application's own setup and are raised where
 * the mistake is written, usually as the application starts; these are raised against a request
 * that has already arrived. Catching this type is how a caller answers such a request without
 * swallowing the former.
 *
 * Nearly always the request is at fault, so a client error is the right answer. The exception is a
 * query whose rows cannot be given an order to page by, which surfaces here as an
 * [InvalidSortException] however the client asked, because whether a query has such an order is
 * only known once the query is in hand.
 */
public open class PaginationException(
    message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)

/**
 * The cursor cannot be continued from: the token is unreadable or altered, it was issued under a
 * different [PaginationConfig.cursorVersion], it anchors an ordering other than the one requested,
 * or one of its values is not valid for the field it anchors.
 */
public class InvalidCursorException(message: String, cause: Throwable? = null) :
    PaginationException(message, cause)

/**
 * The requested order cannot be served: a sort value that is not spelled the way a sort is, a field
 * no registry knows or the configuration does not allow ordering by, or a query with no total order
 * to page along.
 */
public class InvalidSortException(message: String, cause: Throwable? = null) :
    PaginationException(message, cause)

/** The requested page size is not a whole number, or is outside what the configuration allows. */
public class InvalidPageSizeException(message: String, cause: Throwable? = null) :
    PaginationException(message, cause)
