package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldRegistry
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.Table

/**
 * Decides which grouping columns of a grouped query are needed to tell its rows apart.
 *
 * Grouping columns of a table whose key is itself being grouped by are not needed, because the key
 * already determines them. This is the functional dependency SQL itself applies to GROUP BY, and it
 * matters in practice: listing every selected column in GROUP BY is the usual way to write an
 * aggregate query, and ordering by all of them would be pointless.
 */
internal class GroupingColumns(
    registries: List<SortFieldRegistry>,
    private val groupedBy: List<Expression<*>>
) {
    private val groupingKeys = registries.mapNotNull { groupingKeyOrNull(it) }

    /** Returns the grouping columns no grouped key determines, in GROUP BY order. */
    fun needed(): List<Expression<*>> =
        groupedBy.filterNot { grouped -> groupingKeys.any { it.determines(grouped) } }

    private fun groupingKeyOrNull(registry: SortFieldRegistry): GroupingKey? {
        val keyColumns = registry.keyColumns()

        if (keyColumns.isEmpty() || !keyColumns.all { key -> groupedBy.any { it == key } }) return null

        return GroupingKey(keyColumns.first().table, keyColumns)
    }

    /** A table whose whole key is among the grouping columns, and so determines its other columns. */
    private class GroupingKey(private val table: Table, private val columns: List<Column<*>>) {
        fun determines(expression: Expression<*>): Boolean =
            expression is Column<*> && expression.table == table && columns.none { it == expression }
    }
}
