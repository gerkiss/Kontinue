package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldRegistry

/**
 * Marks a table as carrying a [SortFieldRegistry], so that `paginated` can find it on the query's
 * own tables instead of being handed one.
 *
 * ```kotlin
 * object Books : LongIdTable("books"), SortableTable {
 *     val title = varchar("title", 255)
 *
 *     override val registry = sortFieldRegistry {
 *         field(title)
 *     }
 * }
 *
 * Books.selectAll().paginated(pagination, request)
 * ```
 *
 * Each of the query's tables that has one contributes its sort fields and its part of the
 * tie-breaker, because every table can add rows the ordering must tell apart. A joined table
 * without a registry contributes neither, so such a query has to be given a tie-breaker.
 */
public interface SortableTable {

    /**
     * This table's sort fields and tie-breaker, built with [sortFieldRegistry]. Declare it after the
     * columns and the primary key, which the builder reads.
     */
    public val registry: SortFieldRegistry
}
