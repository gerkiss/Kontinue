package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.DefaultLexicographicPredicateBuilder
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.LexicographicPredicateBuilder
import io.github.gerkiss.kontinue.core.PaginationConfig
import org.jetbrains.exposed.v1.core.Op

internal interface WhereClauseBuilder {
    /** Null when the bound plan narrows nothing, so that no WHERE clause is added at all. */
    fun build(config: PaginationConfig, plan: BoundSortPlan): Op<Boolean>?
}

/** See [DefaultOrderByBuilder] on why both sides share [DefaultNullFlagSpecBuilder]. */
internal class DefaultWhereClauseBuilder(
    private val predicateBuilder: LexicographicPredicateBuilder<Op<Boolean>> =
        DefaultLexicographicPredicateBuilder(ExposedPredicateAlgebra),
    private val nullFlagSpecBuilder: NullFlagSpecBuilder = DefaultNullFlagSpecBuilder
) : WhereClauseBuilder {

    override fun build(config: PaginationConfig, plan: BoundSortPlan): Op<Boolean>? =
        predicateBuilder.build(buildComparisonComponents(config, plan))

    private fun buildComparisonComponents(
        config: PaginationConfig,
        plan: BoundSortPlan
    ): List<ExposedComponent> = buildList(plan.fields.size * 2) {
        for (sortField in plan.fields) {
            val pivotValue = sortField.pivotValue

            if (config.nullSortEnabled && sortField.field.reference.isNullable) {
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
                        "Cursor value for non-nullable field '${sortField.field.qualifiedName}' cannot be null"
                    )

                add(ValueComponent(sortField))
            }
        }
    }
}
