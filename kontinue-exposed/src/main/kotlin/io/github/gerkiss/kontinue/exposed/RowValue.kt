package io.github.gerkiss.kontinue.exposed

import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.QueryBuilder

/**
 * A row value, `(a, b, …)`: [expressions] in parentheses, separated by commas. Exposed's own
 * comparison operators, such as `GreaterEqOp`, compare it with another row value of the same length.
 */
internal class RowValue(val expressions: List<Expression<*>>) : Expression<Any>() {

    override fun toQueryBuilder(queryBuilder: QueryBuilder) {
        queryBuilder {
            expressions.appendTo(prefix = "(", postfix = ")") { +it }
        }
    }
}
