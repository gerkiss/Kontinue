package io.github.gerkiss.kontinue.core

/**
 * How a page request is read: its size, its sorts, and the cursors it is allowed to continue from.
 *
 * @param cursorVersion The cursor shape this configuration issues and accepts. A cursor whose
 * version differs is rejected as invalid, so raising this retires every token handed out before a
 * change that made them unreadable — see [SortCursor].
 */
public data class PaginationConfig(
    val defaultPageSize: Int? = null,
    val maxPageSize: Int = 100,
    val defaultSortDirection: SortDirection = SortDirection.ASC,
    val nullSortEnabled: Boolean = true,
    val nullSortOrder: NullSortOrder = NullSortOrder.NULLS_LAST,
    val duplicateSortPolicy: DuplicateSortPolicy = DuplicateSortPolicy.ERROR,
    val unsupportedSortFieldPolicy: UnsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE,
    val cursorVersion: Int = 1
) {
    init {
        require(maxPageSize > 0) { "maxPageSize must be > 0, got: $maxPageSize" }
        if (defaultPageSize != null) {
            require(defaultPageSize > 0) { "defaultPageSize must be > 0, got: $defaultPageSize" }
            require(defaultPageSize <= maxPageSize) {
                "defaultPageSize ($defaultPageSize) must be <= maxPageSize ($maxPageSize)"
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

public enum class UnsupportedSortFieldPolicy {
    ERROR,
    IGNORE
}