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
 * Compares every sort of the plan against the pivot row, one [ValueComponent] per sort, and folds the
 * comparisons with [predicateBuilder]. A cursor that holds no value for a field that is not nullable
 * is rejected with an [InvalidCursorException]. A nullable field's null rows are placed by
 * [PaginationConfig.nullSortOrder], the same as on the ORDER BY side; see [DefaultOrderByBuilder] on
 * why the two have to agree.
 *
 * With [PredicateMode.FAST] the result is led by the first sort's [ValueComponent.atOrAfter] bound,
 * where it has one: `>=` the pivot for ASC and `<=` for DESC. Every row the predicate admits already
 * satisfies it, so it selects nothing more; it is there because a database can start an index range
 * scan from a plain comparison and cannot from the predicate's OR chain alone.
 * [PredicateMode.NORMAL] returns the predicate alone.
 *
 * @param algebra Joins the bound to the predicate, and is what the default predicate builder folds
 * the components with
 */
internal class DefaultWhereClauseBuilder(
    private val algebra: PredicateAlgebra<Op<Boolean>> = ExposedPredicateAlgebra,
    private val predicateBuilder: LexicographicPredicateBuilder<Op<Boolean>> =
        DefaultLexicographicPredicateBuilder(algebra)
) : WhereClauseBuilder {

    override fun build(config: PaginationConfig, plan: BoundSortPlan): Op<Boolean>? {
        val components = buildComparisonComponents(config, plan)
        val predicate = predicateBuilder.build(components) ?: return null
        val bound = components.firstOrNull()
            ?.takeIf { config.predicateMode == PredicateMode.FAST }
            ?.atOrAfter()

        return if (bound == null) predicate else algebra.and(bound, predicate)
    }

    private fun buildComparisonComponents(
        config: PaginationConfig,
        plan: BoundSortPlan
    ): List<ValueComponent<*>> = plan.fields.map { sortField ->
        if (!sortField.field.reference.isNullable && sortField.pivotValue == null) {
            throw InvalidCursorException(
                "Cursor value for non-nullable field '${sortField.field.qualifiedName}' cannot be null."
            )
        }

        ValueComponent(sortField, config.nullSortOrder)
    }
}
