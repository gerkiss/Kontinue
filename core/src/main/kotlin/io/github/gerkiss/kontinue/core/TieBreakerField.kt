package io.github.gerkiss.kontinue.core

/**
 * One component of the tie-breaker: a registered sort field that is appended after the client's
 * own sorts to make the ordering deterministic.
 *
 * Framework integrations are expected to build these from typed column references rather than
 * having callers spell out names, see the `sortFieldRegistry` builder in the Exposed module.
 *
 * @param name Name of a field registered in the same [SortFieldRegistry], either simple ("id")
 * or qualified ("books.id")
 * @param direction Direction to sort this component by, or null to inherit
 * [PaginationConfig.defaultSortDirection]
 */
public data class TieBreakerField(
    val name: String,
    val direction: SortDirection? = null
) {
    init {
        require(name.isNotBlank()) { "Tie-breaker field name must not be blank." }
    }
}
