package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.helpers.request
import io.github.gerkiss.kontinue.exposed.paginated
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Walks every page of [query] on [database], following each cursor into the next request, and
 * returns what [row] reads from the rows in the order they were visited. Repeating or skipping a row
 * is what the tests built on this are looking for, so the pages are kept small enough that several
 * cursors have to decode. Once more rows come back than [query] holds, it fails, so paging that never
 * ends fails the test instead of hanging it. Each page comes from [paginate], which calls the
 * overload that reads the registries from the query unless a test needs another one.
 */
internal fun <T> pageThrough(
    pagination: Pagination,
    query: () -> Query,
    pageSize: Int = 2,
    sorts: List<String> = emptyList(),
    tieBreaker: List<Column<*>>? = null,
    database: Database = TestDatabase.default,
    paginate: Query.(PageRequest) -> Page<ResultRow> = { paginated(pagination, it, tieBreaker = tieBreaker) },
    row: (ResultRow) -> T
): List<T> {
    val rowCount = transaction(database) { query().count() }
    val seen = mutableListOf<T>()
    var cursor: String? = null

    do {
        val request = pagination.request(pageSize = pageSize.toString(), cursor = cursor, sorts = sorts)
        val page = transaction(database) { query().paginate(request) }

        seen += page.items.map(row)
        check(seen.size <= rowCount) { "Paging returned ${seen.size} rows from a query of $rowCount." }
        cursor = page.nextCursor
    } while (cursor != null)

    return seen
}
