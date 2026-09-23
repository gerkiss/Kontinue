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
    sortFieldScreener = DefaultSortFieldScreener,
    sortPlanBuilder = DefaultSortPlanBuilder,
    sortPlanBinder = DefaultSortPlanBinder,
    orderByBuilder = DefaultOrderByBuilder(),
    whereClauseBuilder = DefaultWhereClauseBuilder(),
    sortCursorBuilder = DefaultSortCursorBuilder
)

/**
 * The whole pipeline, in order: decide what makes a row unique, screen out the sorts this query
 * cannot serve, plan the sort order and bind the cursor to it, bind the plan's names to the fields
 * the registries expose, translate that into an ORDER BY and a WHERE clause, fetch one row more
 * than asked for to find out whether another page exists, and read the last row of this page back
 * into the next cursor.
 *
 * Every stage is taken as a parameter rather than reached for directly, so that this stays the one
 * place the pipeline is composed.
 */
internal fun Query.paginated(
    pagination: Pagination,
    registries: List<SortFieldRegistry>,
    request: PageRequest,
    tieBreaker: List<Column<*>>?,
    sortFieldScreener: SortFieldScreener,
    sortPlanBuilder: SortPlanBuilder,
    sortPlanBinder: SortPlanBinder,
    orderByBuilder: OrderByBuilder,
    whereClauseBuilder: WhereClauseBuilder,
    sortCursorBuilder: SortCursorBuilder
): Page<ResultRow> {
    val screened = sortFieldScreener.screen(
        config = pagination.config,
        registries = registries,
        sorts = registries.qualifySorts(request.sorts)
    )

    val plan = sortPlanBuilder.build(
        config = pagination.config,
        tieBreaker = resolveTieBreaker(registries, tieBreaker),
        sorts = screened.supported,
        cursor = request.cursor
    )

    val boundPlan = sortPlanBinder.bind(registries, plan.applied)

    orderBy(*orderByBuilder.build(pagination.config, boundPlan).toExposedOrderBy())

    if (request.cursor != null) {
        whereClauseBuilder.build(pagination.config, boundPlan)?.let { predicate -> andWhere { predicate } }
    }

    val fetched = if (request.pageSize == 0) toList() else limit(request.pageSize + 1).toList()
    val hasNext = request.pageSize != 0 && fetched.size > request.pageSize
    val pageRows = if (hasNext) fetched.take(request.pageSize) else fetched

    val nextCursor = if (hasNext) {
        val resolver = ResultRowReferenceResolver(pageRows.last())
        sortCursorBuilder.build(pagination.config, boundPlan, resolver)
    } else null

    return Page(
        items = pageRows,
        nextCursor = nextCursor?.let { pagination.cursorSerializer.serialize(it) },
        metadata = PageMetadata(
            removedSorts = plan.removed,
            addedSorts = plan.added,
            appliedSorts = plan.applied,
            ignoredSorts = screened.ignored,
            duplicateSorts = request.duplicateSorts
        )
    )
}
