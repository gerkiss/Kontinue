package io.github.gerkiss.kontinue.core

public data class PaginationConfig(
    val defaultPageSize: Int? = null,
    val maxPageSize: Int = 100,
    val defaultTieBreakerField: String = "id",
    val defaultSortDirection: SortDirection = SortDirection.ASC,
    val nullSortEnabled: Boolean = true,
    val nullSortOrder: NullSortOrder = NullSortOrder.NULLS_LAST,
    val duplicateSortPolicy: DuplicateSortPolicy = DuplicateSortPolicy.ERROR,
    val unsupportedSortFieldPolicy: UnsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE
) {
    init {
        require(maxPageSize > 0) { "maxPageSize must be > 0, got: $maxPageSize" }
        require(defaultTieBreakerField.isNotBlank()) { "defaultTieBreakerField must not be blank" }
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