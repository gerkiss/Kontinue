package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.DefaultLexicographicPredicateBuilder
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.LexicographicPredicateBuilder
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateAlgebra
import io.github.gerkiss.kontinue.core.PredicateMode
import org.jetbrains.exposed.v1.core.Op

/** Translates a bound plan into the condition that narrows a page to the rows after its cursor. */
internal interface WhereClauseBuilder {

    /**
     * Returns the condition that holds for exactly the rows after the cursor's row in the plan's
     * order, or null when the plan narrows nothing, so that no WHERE clause is added at all.
     */
    fun build(config: PaginationConfig, plan: BoundSortPlan): Op<Boolean>?
}

/**
 * Compares every sort of the plan against the pivot row and folds the comparisons with
 * [predicateBuilder]. A field that is not nullable is compared by its value, and a cursor that holds
 * no value for it is rejected with an [io.github.gerkiss.kontinue.core.InvalidCursorException]. A
 * nullable field is compared by its null flag first, then by its value unless the pivot holds none.
 *
 * With [PredicateMode.FAST] and a first sort field that is not nullable, the result is led by a
 * bound on that field, `>=` the pivot for ASC and `<=` for DESC. Every row the predicate admits
 * already satisfies it, so it selects nothing more; it is there because a database can start an
 * index range scan from a plain comparison and cannot from the predicate's OR chain alone. A nullable
 * first field orders by its null flag, which is not a column an index can serve, so it gets no
 * bound. [PredicateMode.NORMAL] returns the predicate alone.
 *
 * The null flag comes from [nullFlagSpecBuilder], the same as on the ORDER BY side; see
 * [DefaultOrderByBuilder] on why the two have to agree.
 *
 * @param algebra Joins the bound to the predicate, and is what the default predicate builder folds
 * the components with
 */
internal class DefaultWhereClauseBuilder(
    private val algebra: PredicateAlgebra<Op<Boolean>> = ExposedPredicateAlgebra,
    private val predicateBuilder: LexicographicPredicateBuilder<Op<Boolean>> =
        DefaultLexicographicPredicateBuilder(algebra),
    private val nullFlagSpecBuilder: NullFlagSpecBuilder = DefaultNullFlagSpecBuilder
) : WhereClauseBuilder {

    override fun build(config: PaginationConfig, plan: BoundSortPlan): Op<Boolean>? {
        val components = buildComparisonComponents(config, plan)
        val predicate = predicateBuilder.build(components) ?: return null
        val bound = (components.firstOrNull() as? ValueComponent<*>)
            ?.takeIf { config.predicateMode == PredicateMode.FAST }
            ?.atOrAfter()

        return if (bound == null) predicate else algebra.and(bound, predicate)
    }

    private fun buildComparisonComponents(
        config: PaginationConfig,
        plan: BoundSortPlan
    ): List<ExposedComponent> = buildList(plan.fields.size * 2) {
        for (sortField in plan.fields) {
            val pivotValue = sortField.pivotValue

            if (sortField.field.reference.isNullable) {
                val reference = sortField.field.reference.exposedColumnReference()
                val nullFlagSpec = nullFlagSpecBuilder.build(
                    column = reference.column,
                    sortOrder = config.nullSortOrder,
                    pivotValue = pivotValue
                )
                add(NullComponent(nullFlagSpec))

                if (pivotValue != null) add(ValueComponent(sortField))
            } else {
                if (!sortField.field.reference.isNullable && pivotValue == null)
                    throw InvalidCursorException(
                        "Cursor value for non-nullable field '${sortField.field.qualifiedName}' cannot be null."
                    )

                add(ValueComponent(sortField))
            }
        }
    }
}
