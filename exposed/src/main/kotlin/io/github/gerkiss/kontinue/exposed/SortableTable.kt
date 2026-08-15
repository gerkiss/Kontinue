package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldRegistry

/**
 * Marks an Exposed table as having a [SortFieldRegistry], enabling automatic sort field
 * discovery when calling `paginated` without explicit registry arguments.
 *
 * Example:
 * ```kotlin
 * object Books : LongIdTable("books"), SortableTable {
 *     val title = varchar("title", 255)
 *
 *     override val registry = SortFieldRegistry(
 *         sortField(id),
 *         sortField(title)
 *     )
 * }
 *
 * // Then simply:
 * booksQuery().paginated(pagination, request)
 * ```
 */
public interface SortableTable {
    public val registry: SortFieldRegistry
}