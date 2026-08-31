package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.exposed.utils.toSortOrder

internal interface OrderByBuilder {
    fun build(config: PaginationConfig, plan: BoundSortPlan): List<OrderByEntry>
}

/**
 * The null flag has to come out the same way here and in [WhereClauseBuilder], or the ORDER BY and
 * the WHERE clause would disagree about where the null rows sit and paging would walk past them.
 * Both default to [DefaultNullFlagSpecBuilder], which is what keeps the two sides in step.
 */
internal class DefaultOrderByBuilder(
    private val nullFlagSpecBuilder: NullFlagSpecBuilder = DefaultNullFlagSpecBuilder
) : OrderByBuilder {

    override fun build(
        config: PaginationConfig,
        plan: BoundSortPlan
    ): List<OrderByEntry> = buildList(plan.fields.size * 2) {
        for (sortField in plan.fields) {
            val reference = sortField.field.reference.exposedColumnReference()

            if (config.nullSortEnabled && reference.isNullable) {
                val nullFlagSpec = nullFlagSpecBuilder.build(
                    column = reference.column,
                    sortOrder = config.nullSortOrder,
                    pivotValue = null
                )
                add(OrderByEntry(nullFlagSpec.expression, nullFlagSpec.direction.toSortOrder()))
            }

            add(OrderByEntry(reference.column, sortField.sort.direction.toSortOrder()))
        }
    }
}
