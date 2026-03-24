package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidSortException
import me.gkiss01.pagination.core.PaginationConfig
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.core.UnsupportedSortFieldPolicy
import me.gkiss01.pagination.exposed.utils.toSortOrder
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder

internal data class OrderBySpec(
    val normalizedSorts: List<SortSpec>,
    val appliedSorts: List<SortSpec>,
    val ignoredSorts: List<SortSpec>,
    val orderBy: List<Pair<Expression<*>, SortOrder>>,
    val resolvedSorts: List<ResolvedSortSpec<*>>
)

internal interface OrderBySpecBuilder {
    fun build(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): OrderBySpec
}

internal class DefaultOrderBySpecBuilder(
    private val nullFlagSpecBuilder: NullFlagSpecBuilder = DefaultNullFlagSpecBuilder
) : OrderBySpecBuilder {

    override fun build(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): OrderBySpec {
        val resolvedSorts = resolveSorts(config, registries, normalizedSorts)
        val orderBy = buildOrderByExpressions(config, resolvedSorts)
        val appliedSorts = resolvedSorts.map { it.sort }

        return OrderBySpec(
            normalizedSorts = normalizedSorts,
            appliedSorts = appliedSorts,
            ignoredSorts = normalizedSorts - appliedSorts.toSet(),
            orderBy = orderBy,
            resolvedSorts = resolvedSorts
        )
    }

    private fun resolveSorts(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): List<ResolvedSortSpec<*>> = buildList {
        for (sortSpec in normalizedSorts) {
            val sortField = registries.firstNotNullOfOrNull { it.lookupField(sortSpec.field) }
            if (sortField == null) {
                when (config.unsupportedSortFieldPolicy) {
                    UnsupportedSortFieldPolicy.ERROR ->
                        throw InvalidSortException("Unsupported sort field: '${sortSpec.field}'")

                    UnsupportedSortFieldPolicy.IGNORE -> Unit
                }
            } else {
                add(resolveSortSpec(config, sortSpec, sortField))
            }
        }
    }

    private fun <T : Comparable<T>> resolveSortSpec(
        config: PaginationConfig,
        sortSpec: SortSpec,
        sortField: SortField<T>
    ): ResolvedSortSpec<T> {
        if (!config.nullSortEnabled && sortField.column.columnType.nullable)
            throw InvalidSortException("Sorting by nullable field '${sortSpec.field}' is disabled by configuration")

        return ResolvedSortSpec(
            sort = sortSpec,
            column = sortField.column,
            mapper = sortField.mapper
        )
    }

    private fun buildOrderByExpressions(
        config: PaginationConfig,
        resolvedSorts: List<ResolvedSortSpec<*>>
    ): List<Pair<Expression<*>, SortOrder>> = buildList(resolvedSorts.size * 2) {
        for (sortSpec in resolvedSorts) {
            if (config.nullSortEnabled && sortSpec.isNullable) {
                val nullFlagSpec = nullFlagSpecBuilder.build(
                    column = sortSpec.column,
                    sortOrder = config.nullSortOrder,
                    pivotValue = null
                )
                add(nullFlagSpec.expression to nullFlagSpec.direction.toSortOrder())
            }
            add(sortSpec.column to sortSpec.direction.toSortOrder())
        }
    }
}