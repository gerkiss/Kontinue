package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.DefaultOrderByBuilder
import io.github.gerkiss.kontinue.core.DefaultSortCursorBuilder
import io.github.gerkiss.kontinue.core.DefaultSortFieldScreener
import io.github.gerkiss.kontinue.core.DefaultSortPlanBinder
import io.github.gerkiss.kontinue.core.DefaultSortPlanBuilder
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.OrderByBuilder
import io.github.gerkiss.kontinue.core.Page
import io.github.gerkiss.kontinue.core.PageMetadata
import io.github.gerkiss.kontinue.core.PageRequest
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.SortCursorBuilder
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.SortFieldScreener
import io.github.gerkiss.kontinue.core.SortPlanBinder
import io.github.gerkiss.kontinue.core.SortPlanBuilder
import io.github.gerkiss.kontinue.exposed.utils.toExposedOrderBy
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
 * Registries come in join order, which is what decides the winner when two tables expose the same
 * unqualified name: "id" resolves to the first side's, and either side is still reachable by its
 * qualified name.
 *
 * Do not call `orderBy` on the query: the order is built here, and one set before would take
 * precedence.
 *
 * @param pagination The policies used to read the request and write the cursor
 * @param request The page to serve, as [Pagination.normalizeRequest] read it
 * @param tieBreaker Columns that make every row of the result unique, in place of the tie-breaker
 * derived from the registries. Required when none can be derived: a table without a primary key
 * and without a declared tie-breaker, a joined table without a registry, or a grouping column
 * that is not a registered sort field. Optional otherwise, to shorten a derived one. Each column
 * must be a registered sort field, selected by the query and not nullable. That the columns make
 * every row unique is not checked.
 * @throws InvalidSortException if a requested sort is not allowed
 * @throws IllegalArgumentException if no valid tie-breaker can be found for this query
 * @throws InvalidCursorException if the request's cursor does not match the requested order, or
 * holds a value a field cannot read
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
 * Paginates this query against the registries of the given tables, in the order given rather than
 * the join order, so an unqualified name resolves to the first listed table that has it.
 *
 * A derived tie-breaker comes from the listed tables alone, so a joined table left off the list adds
 * nothing to it: list every table that can add rows, or pass [tieBreaker]. A joined table without a
 * registry of its own needs [tieBreaker] either way.
 *
 * Do not call `orderBy` on the query: the order is built here, and one set before would take
 * precedence.
 *
 * @param pagination The policies used to read the request and write the cursor
 * @param tables The registries to resolve sorts against, in priority order
 * @param request The page to serve, as [Pagination.normalizeRequest] read it
 * @param tieBreaker Columns that make every row of the result unique, in place of the tie-breaker
 * derived from the registries. Required when none can be derived: a table without a primary key
 * and without a declared tie-breaker, a joined table without a registry, or a grouping column
 * that is not a registered sort field. Optional otherwise, to shorten a derived one. Each column
 * must be a registered sort field, selected by the query and not nullable. That the columns make
 * every row unique is not checked.
 * @throws InvalidSortException if a requested sort is not allowed
 * @throws IllegalArgumentException if no valid tie-breaker can be found for this query
 * @throws InvalidCursorException if the request's cursor does not match the requested order, or
 * holds a value a field cannot read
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
 * Paginates this query against registries built elsewhere, for sort fields that belong to no
 * single table, such as one registry that mixes the columns of several tables under names of its
 * own. A derived tie-breaker comes from these registries alone.
 *
 * Do not call `orderBy` on the query: the order is built here, and one set before would take
 * precedence.
 *
 * @param pagination The policies used to read the request and write the cursor
 * @param registries The registries to resolve sorts against, in priority order
 * @param request The page to serve, as [Pagination.normalizeRequest] read it
 * @param tieBreaker Columns that make every row of the result unique, in place of the tie-breaker
 * derived from the registries. Required when none can be derived: a table without a primary key
 * and without a declared tie-breaker, a joined table without a registry, or a grouping column
 * that is not a registered sort field. Optional otherwise, to shorten a derived one. Each column
 * must be a registered sort field, selected by the query and not nullable. That the columns make
 * every row unique is not checked.
 * @throws InvalidSortException if a requested sort is not allowed
 * @throws IllegalArgumentException if no valid tie-breaker can be found for this query
 * @throws InvalidCursorException if the request's cursor does not match the requested order, or
 * holds a value a field cannot read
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
    tieBreakerResolver = DefaultTieBreakerResolver(),
    optionalTablesReader = DefaultOptionalTablesReader(),
    sortFieldScreener = DefaultSortFieldScreener,
    sortPlanBuilder = DefaultSortPlanBuilder,
    sortPlanBinder = DefaultSortPlanBinder,
    orderByBuilder = DefaultOrderByBuilder,
    whereClauseBuilder = DefaultWhereClauseBuilder(),
    sortCursorBuilder = DefaultSortCursorBuilder
)

/**
 * The whole pipeline, in order: find the tables a row can lack; decide what makes a row unique, on
 * the registries as declared; make the fields of those tables nullable, which is how the rows hold
 * them; against those fields, screen out the sorts this query cannot serve, plan the sort order, bind
 * the cursor to it and bind the plan's names; translate that into an ORDER BY and, for a page after
 * the first, a WHERE clause; fetch one row more than asked for to find out whether another page
 * exists, and read the last row of this page back into the next cursor.
 *
 * Every stage is taken as a parameter rather than reached for directly, so that this stays the one
 * place the pipeline is composed.
 */
internal fun Query.paginated(
    pagination: Pagination,
    registries: List<SortFieldRegistry>,
    request: PageRequest,
    tieBreaker: List<Column<*>>?,
    tieBreakerResolver: TieBreakerResolver,
    optionalTablesReader: OptionalTablesReader,
    sortFieldScreener: SortFieldScreener,
    sortPlanBuilder: SortPlanBuilder,
    sortPlanBinder: SortPlanBinder,
    orderByBuilder: OrderByBuilder,
    whereClauseBuilder: WhereClauseBuilder,
    sortCursorBuilder: SortCursorBuilder
): Page<ResultRow> {
    val optionalTables = optionalTablesReader.read(this)
    val tieBreakerFields = tieBreakerResolver.resolve(this, registries, optionalTables, tieBreaker)
    val queriedRegistries = registries.withNullableFieldsIn(optionalTables)

    val screened = sortFieldScreener.screen(
        config = pagination.config,
        registries = queriedRegistries,
        sorts = request.sorts
    )

    val plan = sortPlanBuilder.build(
        config = pagination.config,
        tieBreaker = tieBreakerFields,
        sorts = screened.supported,
        cursor = request.cursor
    )

    val boundPlan = sortPlanBinder.bind(queriedRegistries, plan.applied)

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
            appliedSorts = plan.applied,
            addedSorts = plan.added,
            removedSorts = plan.removed,
            ignoredSorts = screened.ignored,
            duplicateSorts = screened.duplicates
        )
    )
}
