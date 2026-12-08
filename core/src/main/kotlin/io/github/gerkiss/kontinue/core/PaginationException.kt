package io.github.gerkiss.kontinue.core

/**
 * A page this library could not serve.
 *
 * These are separate from the [IllegalArgumentException]s that report a mistake in the application
 * itself: a configuration or a registry declared wrong, or a query that cannot be paged. Those are
 * the developer's to fix; these are raised against a request a client sent, so a client error is the
 * right answer. Catching this type is how a caller answers such a request without swallowing the
 * former.
 */
public open class PaginationException(
    message: String,
    cause: Throwable? = null
) : RuntimeException(message, cause)

/**
 * Paging cannot continue from the cursor: the token is unreadable or altered, it was issued under a
 * different [PaginationConfig.cursorVersion], it anchors an ordering other than the one requested,
 * or one of its values is not valid for the field it anchors.
 */
public class InvalidCursorException(message: String, cause: Throwable? = null) :
    PaginationException(message, cause)

/**
 * The requested order cannot be served: a sort value that cannot be parsed, or a field no registry
 * knows or the configuration does not allow ordering by.
 */
public class InvalidSortException(message: String, cause: Throwable? = null) :
    PaginationException(message, cause)

/** The requested page size is not a whole number, or is outside what the configuration allows. */
public class InvalidPageSizeException(message: String, cause: Throwable? = null) :
    PaginationException(message, cause)
