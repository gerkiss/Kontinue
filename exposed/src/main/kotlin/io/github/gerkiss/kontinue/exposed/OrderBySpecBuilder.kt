package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.*
import io.github.gerkiss.kontinue.exposed.utils.toSortOrder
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
    private val sortFieldLookupResolver: SortFieldLookupResolver = DefaultSortFieldLookupResolver,
    private val nullFlagSpecBuilder: NullFlagSpecBuilder = DefaultNullFlagSpecBuilder
) : OrderBySpecBuilder {

    override fun build(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        normalizedSorts: List<SortSpec>
    ): OrderBySpec {
        val lookup = sortFieldLookupResolver.resolve(config, registries, normalizedSorts)
        val orderBy = buildOrderByExpressions(config, lookup.resolvedFields)

        return OrderBySpec(
            lookup = lookup,
            orderBy = orderBy,
            nullFlagSpecBuilder = nullFlagSpecBuilder
        )
    }

    private fun buildOrderByExpressions(
        config: PaginationConfig,
        resolvedFields: List<ResolvedSortField<*>>
    ): List<Pair<Expression<*>, SortOrder>> = buildList(resolvedFields.size * 2) {
        for (sortField in resolvedFields) {
            val reference = sortField.field.reference.exposedColumnReference()
            if (config.nullSortEnabled && reference.isNullable) {
                val nullFlagSpec = nullFlagSpecBuilder.build(
                    column = reference.column,
                    sortOrder = config.nullSortOrder,
                    pivotValue = null
                )
                add(nullFlagSpec.expression to nullFlagSpec.direction.toSortOrder())
            }
            add(reference.column to sortField.sort.direction.toSortOrder())
        }
    }
}