package me.gkiss01.pagination.exposed

import me.gkiss01.pagination.core.SortDirection
import org.jetbrains.exposed.v1.core.*

internal sealed interface ComparableComponent {
    fun eq(): Op<Boolean>
    fun after(): Op<Boolean>
}

internal class NullFlagComponent(
    private val expression: Expression<Int>,
    private val direction: SortDirection,
    private val pivotExpression: Expression<Int>
) : ComparableComponent {

    override fun eq(): Op<Boolean> = expression eq pivotExpression

    override fun after(): Op<Boolean> = when (direction) {
        SortDirection.ASC -> expression.greater(pivotExpression)
        SortDirection.DESC -> expression.less(pivotExpression)
    }
}

internal class ValueComponent<T : Comparable<T>>(
    private val column: Column<T?>,
    private val direction: SortDirection,
    private val pivotValue: T?
) : ComparableComponent {

    override fun eq(): Op<Boolean> =
        if (pivotValue == null) column.isNull() else column eq pivotValue

    override fun after(): Op<Boolean> {
        if (pivotValue == null) return Op.FALSE
        return when (direction) {
            SortDirection.ASC -> column.greater(pivotValue)
            SortDirection.DESC -> column.less(pivotValue)
        }
    }
}

internal fun <T : Comparable<T>> ResolvedSortSpec<T>.toValueComponent(): ValueComponent<T> =
    ValueComponent(column, direction, pivotValue)

internal fun NullFlagSpec.toNullFlagComponent(): NullFlagComponent =
    NullFlagComponent(expression, direction, pivotExpression)

internal fun buildLexicographicPredicate(components: List<ComparableComponent>): Op<Boolean> {
    var disjunction: Op<Boolean>? = null

    for (i in components.indices) {
        val afterCondition = components[i].after()
        if (afterCondition == Op.FALSE) continue

        var conjunction: Op<Boolean> = afterCondition
        for (j in 0 until i) {
            conjunction = components[j].eq() and conjunction
        }

        disjunction = disjunction?.or(conjunction) ?: conjunction
    }

    return disjunction ?: Op.TRUE
}