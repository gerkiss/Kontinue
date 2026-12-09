package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.map
import io.github.gerkiss.kontinue.core.suites.PagedQuery
import io.github.gerkiss.kontinue.core.suites.PagingOptions
import io.github.gerkiss.kontinue.core.suites.pageThrough
import io.github.gerkiss.kontinue.exposed.column
import io.github.gerkiss.kontinue.exposed.paginated
import io.github.gerkiss.kontinue.exposed.sortFieldRegistries
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Returns [query] as a suite runs it: counted and paginated in a transaction of its own on
 * [database], each row read by [row]. Each page comes from [paginate], which calls the overload that
 * reads the registries from the query, with the suite's options translated into its parameters, unless
 * a test needs another one.
 */
internal fun <T> pagedQuery(
    database: Database,
    query: () -> Query,
    paginate: Query.(Pagination, PageRequest, PagingOptions) -> Page<ResultRow> = { pagination, request, options ->
        paginated(pagination, request, tieBreaker = options.tieBreaker?.let(::columnsNamed))
    },
    row: (ResultRow) -> T
): PagedQuery<T> = object : PagedQuery<T> {

    override fun count(): Int = transaction(database) { query().count().toInt() }

    override fun page(pagination: Pagination, request: PageRequest, options: PagingOptions): Page<T> =
        transaction(database) { query().paginate(pagination, request, options) }.map(row)
}

/** Returns the column behind each of [names], looked up as a sort field among this query's registries. */
private fun Query.columnsNamed(names: List<String>): List<Column<*>> = names.map { name ->
    val field = requireNotNull(sortFieldRegistries().firstNotNullOfOrNull { it.lookupField(name) }) {
        "No sort field named '$name' is registered for this query."
    }

    field.column
}

/**
 * Walks every page of [query] on [database] and returns what [row] reads from the rows in the order
 * they were visited, see the core `pageThrough`. Each page comes from [paginate], which calls the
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
): List<T> = pageThrough(
    pagination = pagination,
    query = pagedQuery(
        database = database,
        query = query,
        paginate = { _, request, _ -> paginate(request) },
        row = row
    ),
    pageSize = pageSize,
    sorts = sorts
)
