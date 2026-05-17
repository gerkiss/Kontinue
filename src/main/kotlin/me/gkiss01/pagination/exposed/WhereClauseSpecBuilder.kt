package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.InvalidCursorException
import me.gkiss01.pagination.core.PaginationConfig
import org.jetbrains.exposed.v1.core.Op

internal interface WhereClauseSpecBuilder {
    fun build(
        config: PaginationConfig,
        orderBy: OrderBySpec
    ): Op<Boolean>
}

internal class DefaultWhereClauseSpecBuilder(
    private val predicateBuilder: LexicographicPredicateBuilder = DefaultLexicographicPredicateBuilder
) : WhereClauseSpecBuilder {

    override fun build(
        config: PaginationConfig,
        orderBy: OrderBySpec
    ): Op<Boolean> {
        val components = buildComparisonComponents(config, orderBy)
        return predicateBuilder.build(components)
    }

    private fun buildComparisonComponents(
        config: PaginationConfig,
        orderBy: OrderBySpec
    ): List<ComparableComponent> = buildList(orderBy.fieldResolution.resolvedSorts.size * 2) {
        for (sortSpec in orderBy.fieldResolution.resolvedSorts) {
            val pivotValue = sortSpec.pivotValue

            if (config.nullSortEnabled && sortSpec.isNullable) {
                val nullFlagSpec = orderBy.nullFlagSpecBuilder.build(
                    column = sortSpec.column,
                    sortOrder = config.nullSortOrder,
                    pivotValue = pivotValue
                )
                add(nullFlagSpec.toNullFlagComponent())

                if (pivotValue != null) add(sortSpec.toValueComponent())
            } else {
                if (!sortSpec.isNullable && pivotValue == null)
                    throw InvalidCursorException("Cursor value for non-nullable field '${sortSpec.field}' cannot be null")

                add(sortSpec.toValueComponent())
            }
        }
    }
}