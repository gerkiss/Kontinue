package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.BoundSortField
import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.*

internal sealed interface ComparableComponent {
    fun eq(): Op<Boolean>
    fun after(): Op<Boolean>
}

/**
 * Builds a lexicographic "is after" predicate over an ordered list of [ComparableComponent]s.
 *
 * Given components [c₀, c₁, ..., cₙ], the predicate expresses:
 * "the current row comes strictly after the pivot row in the composite sort order."
 *
 * The formula is a disjunction of conjunctions, one per component:
 *
 *   (c₀.after())
 *   OR (c₀.eq() AND c₁.after())
 *   OR (c₀.eq() AND c₁.eq() AND c₂.after())
 *   OR ...
 *
 * Each term reads as: "all preceding columns match the pivot exactly, and this column is strictly after."
 *
 * **Dropped terms:** If a component's [ComparableComponent.after] returns [Op.FALSE] (which happens for
 * a [ValueComponent] with a null pivot), its own disjunct term is skipped entirely. However, its
 * [ComparableComponent.eq] still participates as a prefix in every subsequent term — because rows
 * that match on that column can still be ordered by the ones that follow.
 *
 * **Fallback:** If no disjunct term survives (all components have `after() == Op.FALSE`), the result
 * is [Op.TRUE]. In practice this cannot occur, and what rules it out is upstream of
 * [WhereClauseBuilder]: a nullable column only reaches it when `nullSortEnabled` is on, because
 * [io.github.gerkiss.kontinue.core.DefaultSortPlanBinder] rejects the sort otherwise — and with it
 * on, a nullable column always contributes a [NullComponent], whose `after()` is a real SQL
 * comparison. A non-nullable column with a null pivot is rejected outright.
 *
 * **Nullable columns** require a [NullComponent] preceding their [ValueComponent], even when the
 * pivot is non-null. Without it, a plain `column > pivotValue` would silently exclude NULL rows,
 * which come *after* all non-null values under NULLS_LAST ordering.
 *
 * Example — two sort fields: `name ASC` (non-nullable), `score ASC NULLS_LAST` (nullable, pivot = 3.14):
 *
 *   Components: [nameValue, scoreNullFlag, scoreValue]
 *
 *   Predicate:
 *     (name > 'Alice')
 *     OR (name = 'Alice' AND scoreNullFlag > 0)
 *     OR (name = 'Alice' AND scoreNullFlag = 0 AND score > 3.14)
 */
internal interface LexicographicPredicateBuilder {
    fun build(components: List<ComparableComponent>): Op<Boolean>
}

internal object DefaultLexicographicPredicateBuilder : LexicographicPredicateBuilder {

    override fun build(components: List<ComparableComponent>): Op<Boolean> {
        var disjunction: Op<Boolean>? = null

        for (i in components.indices) {
            val afterCondition = components[i].after()
            if (afterCondition == Op.FALSE) continue

            var conjunction: Op<Boolean> = afterCondition
            for (j in i - 1 downTo 0) {
                conjunction = components[j].eq() and conjunction
            }

            disjunction = disjunction?.or(conjunction) ?: conjunction
        }

        return disjunction ?: Op.TRUE
    }
}

internal data class NullComponent(
    val spec: NullFlagSpec
) : ComparableComponent {

    override fun eq(): Op<Boolean> = spec.expression eq spec.pivotExpression

    override fun after(): Op<Boolean> = when (spec.direction) {
        SortDirection.ASC -> spec.expression.greater(spec.pivotExpression)
        SortDirection.DESC -> spec.expression.less(spec.pivotExpression)
    }
}

internal data class ValueComponent<T : Comparable<T>>(
    val field: BoundSortField<T>
) : ComparableComponent {

    private val reference get() = field.field.reference.exposedColumnReference()

    override fun eq(): Op<Boolean> =
        if (field.pivotValue == null) reference.column.isNull()
        else reference.column eq field.pivotValue

    override fun after(): Op<Boolean> {
        val value = field.pivotValue ?: return Op.FALSE
        return when (field.sort.direction) {
            SortDirection.ASC -> reference.column.greater(value)
            SortDirection.DESC -> reference.column.less(value)
        }
    }
}