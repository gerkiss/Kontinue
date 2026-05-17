package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.Page
import me.gkiss01.pagination.core.PageMetadata
import me.gkiss01.pagination.core.PageRequest
import me.gkiss01.pagination.core.Pagination
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.andWhere

/**
 * Paginates this query using sort registries discovered automatically from the query's
 * joined tables. Each table that implements [SortableTable] contributes its [SortFieldRegistry].
 *
 * Registry order follows the join order of the query, which determines priority when
 * multiple tables register the same simple field name (e.g. "id").
 */
fun Query.paginated(
    pagination: Pagination,
    request: PageRequest
): Page<ResultRow> = paginated(
    pagination = pagination,
    tables = targets.filterIsInstance<SortableTable>(),
    request = request
)

/**
 * Paginates this query using the sort registries of the provided tables.
 *
 * Registry order follows the order of [tables], which determines priority when
 * multiple tables register the same simple field name (e.g. "id").
 */
@JvmName("paginatedWithTables")
fun Query.paginated(
    pagination: Pagination,
    tables: List<SortableTable>,
    request: PageRequest
): Page<ResultRow> = paginated(
    pagination = pagination,
    registries = tables.map { it.registry },
    request = request
)

/**
 * Paginates this query using the provided sort registries.
 *
 * Prefer the auto-discovery overload when tables implement [SortableTable].
 * Use this overload when you need explicit control over registry ordering or
 * when working with tables that don't implement [SortableTable].
 */
@JvmName("paginatedWithRegistries")
fun Query.paginated(
    pagination: Pagination,
    registries: List<SortFieldRegistry>,
    request: PageRequest
): Page<ResultRow> = paginated(
    pagination = pagination,
    registries = registries,
    request = request,
    orderBySpecBuilder = DefaultOrderBySpecBuilder(),
    whereClauseSpecBuilder = DefaultWhereClauseSpecBuilder(),
    cursorBuilder = DefaultSortCursorBuilder()
)

internal fun Query.paginated(
    pagination: Pagination,
    registries: List<SortFieldRegistry>,
    request: PageRequest,
    orderBySpecBuilder: OrderBySpecBuilder,
    whereClauseSpecBuilder: WhereClauseSpecBuilder,
    cursorBuilder: SortCursorBuilder
): Page<ResultRow> {
    val orderBySpec = orderBySpecBuilder.build(pagination.config, registries, request.normalizedSorts)
    orderBy(*orderBySpec.orderBy.toTypedArray())

    val hasCursor = request.normalizedSorts.any { it.pivotValue != null }
    if (hasCursor) andWhere { whereClauseSpecBuilder.build(pagination.config, orderBySpec) }

    val fetched = if (request.pageSize == 0) toList() else limit(request.pageSize + 1).toList()
    val hasNext = request.pageSize != 0 && fetched.size > request.pageSize
    val pageRows = if (hasNext) fetched.take(request.pageSize) else fetched

    val nextCursor = if (hasNext) cursorBuilder.build(orderBySpec, pageRows.last()) else null

    return Page(
        items = pageRows,
        nextCursor = nextCursor?.let { pagination.cursorCodec.encode(it) },
        metadata = PageMetadata(
            removedSorts = request.removedSorts,
            addedSorts = request.addedSorts,
            appliedSorts = orderBySpec.fieldResolution.appliedSorts,
            ignoredSorts = orderBySpec.fieldResolution.ignoredSorts
        )
    )
}