package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortPlan
import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.PaginationConfig
import org.jetbrains.exposed.v1.core.Op

internal interface WhereClauseBuilder {
    fun build(config: PaginationConfig, plan: BoundSortPlan): Op<Boolean>
}

/** See [DefaultOrderByBuilder] on why both sides share [DefaultNullFlagSpecBuilder]. */
internal class DefaultWhereClauseBuilder(
    private val predicateBuilder: LexicographicPredicateBuilder = DefaultLexicographicPredicateBuilder,
    private val nullFlagSpecBuilder: NullFlagSpecBuilder = DefaultNullFlagSpecBuilder
) : WhereClauseBuilder {

    override fun build(config: PaginationConfig, plan: BoundSortPlan): Op<Boolean> =
        predicateBuilder.build(buildComparisonComponents(config, plan))

    private fun buildComparisonComponents(
        config: PaginationConfig,
        plan: BoundSortPlan
    ): List<ComparableComponent> = buildList(plan.fields.size * 2) {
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
