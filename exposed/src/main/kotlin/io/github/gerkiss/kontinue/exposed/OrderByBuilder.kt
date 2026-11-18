package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.exposed.utils.toSortOrder

/** Translates a bound plan into the ORDER BY terms that sort rows the way the plan orders them. */
internal interface OrderByBuilder {

    /** Returns the terms, outermost first, with the null rows of a nullable field where [config] puts them. */
    fun build(config: PaginationConfig, plan: BoundSortPlan): List<OrderByEntry>
}

/**
 * One term per sort, in plan order and in the sort's own direction. A nullable field is preceded by
 * its null flag, which [nullFlagSpecBuilder] builds from [PaginationConfig.nullSortOrder], so the null
 * rows are placed on one definite side of the others whatever the dialect would do.
 *
 * The null flag has to come out the same way here and in [WhereClauseBuilder], or the ORDER BY and
 * the WHERE clause would disagree about where the null rows sit and paging would skip them.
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

            if (reference.isNullable) {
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
