package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.PaginationConfig
import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.exposed.utils.toSortOrder
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder

internal interface OrderBySpecBuilder {
    fun build(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): OrderBySpec
}

internal class DefaultOrderBySpecBuilder(
    private val sortFieldResolver: SortFieldResolver = DefaultSortFieldResolver,
    private val nullFlagSpecBuilder: NullFlagSpecBuilder = DefaultNullFlagSpecBuilder
) : OrderBySpecBuilder {

    override fun build(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): OrderBySpec {
        val fieldResolution = sortFieldResolver.resolve(config, registries, normalizedSorts)
        val orderBy = buildOrderByExpressions(config, fieldResolution.resolvedSorts)

        return OrderBySpec(
            fieldResolution = fieldResolution,
            orderBy = orderBy,
            nullFlagSpecBuilder = nullFlagSpecBuilder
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