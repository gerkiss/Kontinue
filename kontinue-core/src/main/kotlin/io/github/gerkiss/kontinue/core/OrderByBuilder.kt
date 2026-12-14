package io.github.gerkiss.kontinue.core

/** Translates a bound plan into the ORDER BY terms that sort rows the way the plan orders them. */
public interface OrderByBuilder {

    /** Returns the terms, outermost first, with the null rows of a nullable field where [config] puts them. */
    public fun build(config: PaginationConfig, plan: BoundSortPlan): List<OrderTerm>
}

/**
 * One term per sort, in plan order and in the sort's own direction. A nullable field's term also
 * places its null rows where [PaginationConfig.nullSortOrder] says.
 *
 * The null rows have to sit in the same place here and in the cursor's condition, or the ORDER BY and
 * the WHERE clause would disagree about which rows come after the cursor and paging would skip them.
 * Both read [PaginationConfig.nullSortOrder] for it.
 */
public object DefaultOrderByBuilder : OrderByBuilder {

    override fun build(config: PaginationConfig, plan: BoundSortPlan): List<OrderTerm> =
        plan.fields.map { sortField ->
            OrderTerm(
                field = sortField.field,
                direction = sortField.sort.direction,
                nulls = if (sortField.field.reference.isNullable) config.nullSortOrder else null
            )
        }
}
