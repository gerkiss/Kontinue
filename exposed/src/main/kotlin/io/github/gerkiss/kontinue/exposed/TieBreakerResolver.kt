package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.TieBreakerField
import io.github.gerkiss.kontinue.exposed.utils.qualifiedName
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Query

/** Decides what makes every row of a query's result unique, so that the rows have a unique order to page by. */
internal interface TieBreakerResolver {

    /**
     * Returns the tie-breaker fields of [query], from the registries as declared, before any field is
     * made nullable for the query; [explicitColumns] are the columns passed to `paginated`, or null.
     *
     * @throws InvalidSortException if no tie-breaker can be found for the query
     */
    fun resolve(
        query: Query,
        registries: List<SortFieldRegistry>,
        explicitColumns: List<Column<*>>?
    ): List<TieBreakerField>
}

/**
 * The tie-breaker belongs to the query rather than to any single table, because the same tables
 * produce different result grains depending on how they are joined and grouped. Explicit columns
 * are taken as given, each resolved to the sort field registered for it. Otherwise the tie-breaker
 * is derived from the participating registries: from the grouping columns of a grouped query, and
 * from every registry's own tie-breaker otherwise. Either way, every tie-breaker field must be
 * registered, not nullable and selected by the query, or it is rejected with an
 * [InvalidSortException].
 */
internal class DefaultTieBreakerResolver : TieBreakerResolver {

    override fun resolve(
        query: Query,
        registries: List<SortFieldRegistry>,
        explicitColumns: List<Column<*>>?
    ): List<TieBreakerField> {
        val tieBreaker = when {
            explicitColumns != null -> explicitColumns.map { registries.tieBreakerFor(it) }
            else -> query.deriveTieBreaker(registries)
        }

        if (tieBreaker.isEmpty()) {
            throw InvalidSortException(
                "No tie-breaker could be determined for this query, so its rows would have no unique " +
                    "order to page by. Declare one on the table's sortFieldRegistry, or pass it to " +
                    "paginated(tieBreaker = ...)."
            )
        }

        tieBreaker.forEach { tieBreakerField ->
            val field = registries.firstNotNullOfOrNull { it.lookupField(tieBreakerField.name) }
                ?: throw InvalidSortException(
                    "Tie-breaker field '${tieBreakerField.name}' is not registered by any of this query's tables."
                )

            requireNotNullable(field)
            query.requireProjected(field)
        }

        return tieBreaker
    }
}

/**
 * Uses every participating registry's tie-breaker, in join order. A joined table adds rows to the
 * result, so its key is needed to tell those rows apart. For joins that do not fan out this is
 * one column longer than strictly necessary, which is why the explicit override exists.
 *
 * Grouping replaces this entirely rather than narrowing it, see [groupingTieBreaker].
 */
private fun Query.deriveTieBreaker(registries: List<SortFieldRegistry>): List<TieBreakerField> {
    if (groupedByColumns.isNotEmpty()) return groupingTieBreaker(registries)

    val untracked = sides().filter { it.sortFieldRegistryOrNull() == null }

    if (untracked.isNotEmpty()) {
        throw InvalidSortException(
            "Cannot derive a tie-breaker because ${untracked.joinToString { it.tableName }} " +
                "contributes no sort field registry. Pass it to paginated(tieBreaker = ...)."
        )
    }

    return registries.flatMap { it.tieBreaker }.distinctBy { it.name }
}

/**
 * A grouped query returns one row per distinct combination of its grouping columns, so those
 * columns are what makes a row unique, and the tables' own tie-breakers say nothing about it.
 *
 * Keeping only the tie-breakers that also happen to be grouping columns would be wrong in both
 * directions: grouping by a non-key column leaves nothing at all, and grouping by a key plus a
 * column the key does not determine keeps just the key, which repeats across groups and would
 * skip rows.
 *
 * Grouping columns of a table whose key is itself being grouped by are dropped, because the key
 * already determines them. This is the functional dependency SQL itself applies to GROUP BY, and
 * it matters in practice: listing every selected column in GROUP BY is the usual way to write an
 * aggregate query, and ordering by all of them would be pointless.
 */
private fun Query.groupingTieBreaker(registries: List<SortFieldRegistry>): List<TieBreakerField> {
    val groupingKeys = registries.mapNotNull { it.groupingKeyOrNull(groupedByColumns) }

    return groupedByColumns
        .filterNot { grouped -> groupingKeys.any { it.determines(grouped) } }
        .map { grouped ->
            val field = registries
                .firstNotNullOfOrNull { registry -> registry.fields.firstOrNull { it.matches(grouped) } }
                ?: throw InvalidSortException(
                    "This query groups by '${grouped.describe()}', which is not registered as a sort " +
                        "field. A grouped query can only be paged on its grouping columns, because that " +
                        "is what makes a row unique. Register it, or pass a tie-breaker to " +
                        "paginated(tieBreaker = ...)."
                )

            TieBreakerField(field.qualifiedName)
        }
}

/** A table whose whole key is among the grouping columns, and so determines its other columns. */
private class GroupingKey(private val table: Table, private val columns: List<Column<*>>) {
    fun determines(expression: Expression<*>): Boolean =
        expression is Column<*> && expression.table == table && columns.none { it == expression }
}

private fun SortFieldRegistry.groupingKeyOrNull(groupedBy: List<Expression<*>>): GroupingKey? {
    val keyColumns = tieBreaker.mapNotNull { lookupField(it.name)?.column }

    if (keyColumns.isEmpty() || keyColumns.size != tieBreaker.size) return null
    if (!keyColumns.all { key -> groupedBy.any { it == key } }) return null

    return GroupingKey(keyColumns.first().table, keyColumns)
}

private fun List<SortFieldRegistry>.tieBreakerFor(column: Column<*>): TieBreakerField {
    val field = firstNotNullOfOrNull { registry -> registry.fields.firstOrNull { it.matches(column) } }
        ?: throw InvalidSortException(
            "Column '${column.qualifiedName}' cannot be used as a tie-breaker " +
                "because it is not registered as a sort field."
        )

    return TieBreakerField(field.qualifiedName)
}

private fun requireNotNullable(field: SortField<*>) {
    if (!field.reference.isNullable) return

    throw InvalidSortException(
        "Tie-breaker field '${field.qualifiedName}' is nullable, so rows sharing a null value in " +
            "it are ordered by nothing and paging could skip or repeat them. Pass a non-nullable " +
            "column to paginated(tieBreaker = ...)."
    )
}

private fun Query.requireProjected(field: SortField<*>) {
    if (set.fields.containsColumnOf(field)) return

    throw InvalidSortException(
        "Tie-breaker field '${field.qualifiedName}' is not part of this query's projection, so it " +
            "cannot be read back into a cursor. Select the column, or pass a different " +
            "tie-breaker to paginated(tieBreaker = ...)."
    )
}

/** Null for references that are not backed by a column, which cannot come from this module. */
private val SortField<*>.column: Column<*>?
    get() = (reference as? ColumnReference<*>)?.column

private fun SortField<*>.matches(other: Expression<*>): Boolean = column == other

private fun List<Expression<*>>.containsColumnOf(field: SortField<*>): Boolean {
    val column = field.column ?: return false
    return filterIsInstance<Column<*>>().any { it == column }
}

/** Grouping is not limited to columns, and an expression has no name to report. */
private fun Expression<*>.describe(): String =
    if (this is Column<*>) qualifiedName else toString()
