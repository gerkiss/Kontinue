package io.github.gerkiss.kontinue.core

/**
 * How a page request is read: its size, its sorts, and the cursors it is allowed to continue from.
 *
 * @param defaultPageSize The page size for a request that asks for none. When null, the request
 * falls back to [maxPageSize], so a page is always bounded even with nothing configured.
 * @param maxPageSize The largest page a client may ask for. It stays below [Int.MAX_VALUE]
 * because a page is fetched with room for one row beyond it, which is what reveals whether a
 * next page exists.
 * @param defaultSortDirection The direction for a sort that names none — a request of "title"
 * rather than "title,desc" — and for a [TieBreakerField] declared without one.
 * @param nullableSortFieldPolicy Whether a client may sort by a field that is nullable. Rejecting
 * one is a request failure, not a declaration failure: registering a nullable field stays legal,
 * and only a request that asks to order by it is turned away. When they are allowed,
 * [nullSortOrder] decides where their null rows land.
 * @param nullSortOrder Where the null rows of a nullable sort field land: before every value or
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

public enum class NullSortOrder {
    NULLS_FIRST,
    NULLS_LAST
}

public enum class DuplicateSortPolicy {
    ERROR,
    FIRST_WINS,
    LAST_WINS
}

public enum class UnlimitedPageSizePolicy {
    ERROR,
    ALLOW
}

public enum class UnsupportedSortFieldPolicy {
    ERROR,
    IGNORE
}

public enum class NullableSortFieldPolicy {
    ERROR,
    ALLOW
}