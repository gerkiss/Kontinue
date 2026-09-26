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
 * Every table a query reads from has to have one, because each of them can add rows the ordering
 * must tell apart. A query that joins a table without a registry cannot derive a tie-breaker, and
 * has to be given one.
 */
public interface SortableTable {
    public val registry: SortFieldRegistry
}
