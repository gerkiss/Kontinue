package io.github.gerkiss.kontinue.core

/**
 * How a page request is read — its size, its sorts and the cursors it may continue from — and how
 * the condition that continues from a cursor is written.
 *
 * @param defaultPageSize The page size for a request that asks for none. When null, the request
 * falls back to [maxPageSize], so a page is always bounded even with nothing configured.
 * @param maxPageSize The largest page a client may ask for. It stays below [Int.MAX_VALUE]
 * because a page is fetched with room for one row beyond it, which is what reveals whether a
 * next page exists.
 * @param defaultSortDirection The direction for a sort that names none — a request of "title"
 * rather than "title,desc" — and for a [TieBreakerField] declared without one when no sort comes
 * before it. Otherwise such a field follows the direction of the sort before it.
 * @param nullableSortFieldPolicy Whether a client may sort by a field that is nullable. Rejecting
 * one is a request failure, not a declaration failure: registering a nullable field stays legal,
 * and only a request that asks to order by it is turned away. When they are allowed,
 * [nullSortOrder] decides where their null rows are placed.
 * @param nullSortOrder Where the null rows of a nullable sort field are placed: before every value or
 * after every value. SQL leaves this to the dialect, so it is decided here and written into the
 * ordering explicitly, which is also what lets a cursor page across the null boundary.
 * @param duplicateSortPolicy What to do when a request names one field twice, which it can do
 * under two spellings — "title" and "books.title" are the same field once resolved. Rejected by
 * default; [DuplicateSortPolicy.FIRST_WINS] and [DuplicateSortPolicy.LAST_WINS] keep one of them
 * and report the rest in [PageMetadata.duplicateSorts].
 * @param unsupportedSortFieldPolicy Whether a client may name a field no registry knows. Rejected
 * by default, because the alternative is a page ordered differently from what was asked for, with
 * nothing in the response saying so except [PageMetadata.ignoredSorts]. Set it to
 * [UnsupportedSortFieldPolicy.IGNORE] where a client is expected to send sorts the schema may not
 * have.
 * @param unlimitedPageSizePolicy What a requested page size of 0 means, which is a request for
 * every row at once. Rejected by default, so the page cap cannot be lifted from outside; an
 * application that wants the whole result builds its own [PageRequest] instead.
 * @param predicateMode How the condition that continues from a cursor is written.
 * [PredicateMode.NORMAL] writes the cursor's condition only. [PredicateMode.FAST] puts a redundant
 * bound at the cursor's position in front of it, which selects nothing more but gives the database
 * a range to start from where the condition alone is only a filter. The same rows come back either
 * way.
 * @param cursorVersion The cursor shape this configuration issues and accepts. A cursor whose
 * version differs is rejected as invalid, so raising this retires every token handed out before a
 * change that made them unreadable — see [SortCursor].
 */
public data class PaginationConfig(
    val defaultPageSize: Int? = null,
    val maxPageSize: Int = 100,
    val defaultSortDirection: SortDirection = SortDirection.ASC,
    val nullableSortFieldPolicy: NullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW,
    val nullSortOrder: NullSortOrder = NullSortOrder.NULLS_LAST,
    val duplicateSortPolicy: DuplicateSortPolicy = DuplicateSortPolicy.ERROR,
    val unsupportedSortFieldPolicy: UnsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR,
    val unlimitedPageSizePolicy: UnlimitedPageSizePolicy = UnlimitedPageSizePolicy.ERROR,
    val predicateMode: PredicateMode = PredicateMode.NORMAL,
    val cursorVersion: Int = 1
) {
    init {
        require(maxPageSize > 0) { "maxPageSize must be > 0, got: $maxPageSize." }
        require(maxPageSize < Int.MAX_VALUE) {
            "maxPageSize must be < ${Int.MAX_VALUE}, because one row beyond the page is fetched to " +
                "detect a next page, and there is no room for it at that size."
        }
        if (defaultPageSize != null) {
            require(defaultPageSize > 0) { "defaultPageSize must be > 0, got: $defaultPageSize." }
            require(defaultPageSize <= maxPageSize) {
                "defaultPageSize must be <= maxPageSize, got: $defaultPageSize and $maxPageSize."
            }
        }
    }
}

/** How the condition that continues from a cursor is written. The rows it selects are the same either way. */
public enum class PredicateMode {

    /** The cursor's condition only. */
    NORMAL,

    /**
     * The cursor's condition, led by a bound at the cursor's position: `>=` it for an ascending sort,
     * `<=` for a descending one. The bound covers the leading sort fields while they share one
     * direction, and a nullable one while the cursor holds a value for it and its nulls come first.
     * Where the database seeks on row values it compares them as one, as in `(status, id) >= ('B', 7)`;
     * elsewhere it compares the first field alone.
     */
    FAST
}

/** Where the null rows of a nullable sort field sit relative to the rows that have a value. */
public enum class NullSortOrder {

    /** Nulls before every value. */
    NULLS_FIRST,

    /** Nulls after every value. */
    NULLS_LAST
}

/** What to do with a request that names the same sort field more than once. */
public enum class DuplicateSortPolicy {

    /** Reject the request with an [InvalidSortException]. */
    ERROR,

    /** Order by the first occurrence, and report the rest in [PageMetadata.duplicateSorts]. */
    FIRST_WINS,

    /** Order by the last occurrence, and report the rest in [PageMetadata.duplicateSorts]. */
    LAST_WINS
}

/** What a requested page size of 0, which asks for every row at once, is taken to mean. */
public enum class UnlimitedPageSizePolicy {

    /** Reject it with an [InvalidPageSizeException], so the page cap cannot be lifted from outside. */
    ERROR,

    /** Serve it, returning the whole result as one page with no cursor after it. */
    ALLOW
}

/** What to do with a request that sorts by a field none of the query's registries knows. */
public enum class UnsupportedSortFieldPolicy {

    /** Reject the request with an [InvalidSortException]. */
    ERROR,

    /** Drop the sort, and report it in [PageMetadata.ignoredSorts]. */
    IGNORE
}

/** Whether a client may order by a field whose value can be null. */
public enum class NullableSortFieldPolicy {

    /** Reject such a request with an [InvalidSortException]. The field stays registered either way. */
    ERROR,

    /** Serve it, placing the null rows where [PaginationConfig.nullSortOrder] says. */
    ALLOW
}
