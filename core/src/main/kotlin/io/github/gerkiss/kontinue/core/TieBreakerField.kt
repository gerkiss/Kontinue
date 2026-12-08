package io.github.gerkiss.kontinue.core

/**
 * One field of the tie-breaker: a registered sort field appended after the client's own sorts so
 * that the order is unique.
 *
 * A cursor page is only correct if no two rows compare equal on the full ordering. Where they do,
 * a page boundary can fall between them, and the next page skips or repeats rows. Deriving a
 * tie-breaker that makes the order unique is the framework integration's job, and these are the
 * expectations it is held to.
 *
 * **It belongs to the result, not to a table.** Joining changes which rows the result holds, so
 * every side that can add rows contributes. A tie-breaker derived from one table alone is wrong
 * for a join that fans out.
 *
 * **Grouping replaces it rather than narrowing it.** A grouped result holds one row per distinct
 * combination of its grouping values, so those values are what makes a row unique; the underlying
 * tables' keys say nothing about it.
 *
 * **Every tie-breaker field is a registered sort field.** The next page continues from its
 * value, so that value has to survive a round trip through a cursor, which only a registered field
 * can do.
 *
 * **No tie-breaker field is nullable.** Rows sharing a null are ordered by nothing that follows, so a
 * page boundary can fall between them — [SortFieldRegistry] rejects a nullable one outright.
 *
 * **Every tie-breaker field is readable from the result.** A value the result does not carry cannot be
 * written into the cursor the next page continues from.
 *
 * **It fails rather than guesses.** Paging without a unique order returns wrong pages and says
 * nothing, so an integration that cannot derive one raises an [IllegalArgumentException].
 *
 * What core does with the result: [SortPlanBuilder] appends the fields the client did not request,
 * and drops any client sort that follows the point where the order is already unique,
 * because such a sort cannot affect it.
 *
 * Framework integrations are expected to build these from typed column references rather than
 * having callers spell out names, see the `sortFieldRegistry` builder in the Exposed module.
 *
 * @param name Name of a field registered in the same [SortFieldRegistry], either simple ("id")
 * or qualified ("books.id")
 * @param direction Direction to sort this field by, or null to follow the sort before it, and
 * [PaginationConfig.defaultSortDirection] when there is none
 */
public data class TieBreakerField(
    val name: String,
    val direction: SortDirection? = null
) {
    init {
        require(name.isNotBlank()) { "Tie-breaker field name must not be blank." }
    }
}
