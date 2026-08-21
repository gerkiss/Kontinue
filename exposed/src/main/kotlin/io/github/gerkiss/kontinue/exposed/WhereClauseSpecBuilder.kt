package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.PaginationConfig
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
    ): List<ComparableComponent> = buildList(orderBy.lookup.resolvedFields.size * 2) {
        for (sortField in orderBy.lookup.resolvedFields) {
            val pivotValue = sortField.pivotValue

            if (config.nullSortEnabled && sortField.field.reference.isNullable) {
                val reference = sortField.field.reference.exposedColumnReference()
                val nullFlagSpec = orderBy.nullFlagSpecBuilder.build(
                    column = reference.column,
                    sortOrder = config.nullSortOrder,
                    pivotValue = pivotValue
                )
                add(NullComponent(nullFlagSpec))

                if (pivotValue != null) add(ValueComponent(sortField))
            } else {
                if (!sortField.field.reference.isNullable && pivotValue == null)
                    throw InvalidCursorException(
                        "Cursor value for non-nullable field '${sortField.field.qualifiedName}' cannot be null"
                    )

                add(ValueComponent(sortField))
            }
        }
    }
}