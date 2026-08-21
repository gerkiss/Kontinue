package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.*
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.andWhere

/**
 * Paginates this query using sort registries discovered automatically from the query's
 * joined tables. Each table that implements [SortableTable] contributes its [SortFieldRegistry].
 *
 * An aliased table contributes its own copy of the registry, named after the alias, so that both
 * halves of a self-join can be sorted on and told apart.
 *
 * Registry order follows the join order of the query, which determines priority when
 * multiple tables register the same simple field name (e.g. "id").
 *
 * @param tieBreaker Columns that make this query's row order unique, overriding what the
 * registries would give. Needed when a join fans out in a way the library cannot see, or when
 * the derived tie-breaker is longer than the query needs.
 */
public fun Query.paginated(
    pagination: Pagination,
    request: PageRequest,
    tieBreaker: List<Column<*>>? = null
): Page<ResultRow> = paginated(
    pagination = pagination,
    registries = sortFieldRegistries(),
    request = request,
    tieBreaker = tieBreaker
)

/**
 * Paginates this query using the sort registries of the provided tables.
 *
 * Registry order follows the order of [tables], which determines priority when
 * multiple tables register the same simple field name (e.g. "id").
 */
@JvmName("paginatedWithTables")
public fun Query.paginated(
    pagination: Pagination,
    tables: List<SortableTable>,
    request: PageRequest,
    tieBreaker: List<Column<*>>? = null
): Page<ResultRow> = paginated(
    pagination = pagination,
    registries = tables.map { it.registry },
    request = request,
    tieBreaker = tieBreaker
)

/**
 * Paginates this query using the provided sort registries.
 *
 * Prefer the auto-discovery overload when tables implement [SortableTable].
 * Use this overload when you need explicit control over registry ordering or
 * when working with tables that don't implement [SortableTable].
 */
@JvmName("paginatedWithRegistries")
public fun Query.paginated(
    pagination: Pagination,
    registries: List<SortFieldRegistry>,
    request: PageRequest,
    tieBreaker: List<Column<*>>? = null
): Page<ResultRow> = paginated(
    pagination = pagination,
    registries = registries,
    request = request,
    tieBreaker = tieBreaker,
    sortPlanBuilder = DefaultSortPlanBuilder,
    orderBySpecBuilder = DefaultOrderBySpecBuilder(),
    whereClauseSpecBuilder = DefaultWhereClauseSpecBuilder(),
    cursorBuilder = DefaultSortCursorBuilder
)

internal fun Query.paginated(
    pagination: Pagination,
    registries: List<SortFieldRegistry>,
    request: PageRequest,
    tieBreaker: List<Column<*>>?,
    sortPlanBuilder: SortPlanBuilder,
    orderBySpecBuilder: OrderBySpecBuilder,
    whereClauseSpecBuilder: WhereClauseSpecBuilder,
    cursorBuilder: SortCursorBuilder
): Page<ResultRow> {
    val plan = sortPlanBuilder.build(
        config = pagination.config,
        tieBreaker = resolveTieBreaker(registries, tieBreaker),
        requestedSorts = registries.qualifySorts(request.sorts),
        cursor = request.cursor
    )

    val orderBySpec = orderBySpecBuilder.build(pagination.config, registries, plan.normalizedSorts)
    orderBy(*orderBySpec.orderBy.toTypedArray())

    val hasCursor = plan.normalizedSorts.any { it.pivotValue != null }
    if (hasCursor) andWhere { whereClauseSpecBuilder.build(pagination.config, orderBySpec) }

    val fetched = if (request.pageSize == 0) toList() else limit(request.pageSize + 1).toList()
    val hasNext = request.pageSize != 0 && fetched.size > request.pageSize
    val pageRows = if (hasNext) fetched.take(request.pageSize) else fetched

    val nextCursor = if (hasNext) {
        val resolver = ResultRowReferenceResolver(pageRows.last())
        cursorBuilder.build(orderBySpec.lookup, resolver)
    } else null

    return Page(
        items = pageRows,
        nextCursor = nextCursor?.let { pagination.cursorCodec.encode(it) },
        metadata = PageMetadata(
            removedSorts = plan.removedSorts,
            addedSorts = plan.addedSorts,
            appliedSorts = orderBySpec.lookup.appliedSorts,
            ignoredSorts = orderBySpec.lookup.ignoredSorts
        )
    )
}
