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
 * One term per sort, in plan order and in the sort's own direction. A nullable field's term also
 * places its null rows, as [PaginationConfig.nullSortOrder] says, whatever the dialect would do on
 * its own. Exposed writes that the way the dialect allows: `NULLS FIRST` or `NULLS LAST` where the
 * dialect has them, the plain direction where it already places nulls there, and an extra sort key
 * that sorts the nulls apart otherwise.
 *
 * The null rows have to sit in the same place here and in [WhereClauseBuilder], or the ORDER BY and
 * the WHERE clause would disagree about which rows come after the cursor and paging would skip them.
 * Both read [PaginationConfig.nullSortOrder] for it.
 */
internal class DefaultOrderByBuilder : OrderByBuilder {

    override fun build(
        config: PaginationConfig,
        plan: BoundSortPlan
    ): List<OrderByEntry> = plan.fields.map { sortField ->
        val reference = sortField.field.reference.exposedColumnReference()
        val sortOrder = if (reference.isNullable) {
            sortField.sort.direction.toSortOrder(config.nullSortOrder)
        } else {
            sortField.sort.direction.toSortOrder()
        }

        OrderByEntry(reference.column, sortOrder)
    }
}
