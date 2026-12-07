package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.TieBreakerField
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Query

/** Decides what makes every row of a query's result unique, so that the rows have a unique order to page by. */
internal interface TieBreakerResolver {

    /**
     * Returns the tie-breaker fields of [query], from the registries as declared, before any field is
     * made nullable for the query; [optionalTables] are the tables a row of [query] can lack, and
     * [explicitColumns] are the columns passed to `paginated`, or null.
     *
     * @throws InvalidSortException if no tie-breaker can be found for the query
     */
    fun resolve(
        query: Query,
        registries: List<SortFieldRegistry>,
        optionalTables: Set<Table>,
        explicitColumns: List<Column<*>>?
    ): List<TieBreakerField>
}

/**
 * The tie-breaker belongs to the query rather than to any single table, because the same tables
 * produce different result grains depending on how they are joined and grouped. Explicit columns
 * are taken as given, each resolved to the sort field registered for it. Otherwise the tie-breaker
 * is derived from the participating registries: from the grouping columns of a grouped query, see
 * [groupingTieBreaker], and from the registries' own tie-breakers otherwise, leaving out each one the
 * joins determine, see [keysTieBreaker]. Either way, every tie-breaker field must be registered, not
 * nullable and selected by the query, or it is rejected with an [InvalidSortException].
 */
internal class DefaultTieBreakerResolver : TieBreakerResolver {

    override fun resolve(
        query: Query,
        registries: List<SortFieldRegistry>,
        optionalTables: Set<Table>,
        explicitColumns: List<Column<*>>?
    ): List<TieBreakerField> {
        val tieBreaker = when {
            explicitColumns != null -> explicitTieBreaker(registries, explicitColumns)
            query.groupedByColumns.isNotEmpty() -> groupingTieBreaker(registries, query.groupedByColumns)
            else -> keysTieBreaker(query, registries, optionalTables)
        }

        if (tieBreaker.isEmpty()) {
            throw InvalidSortException(
                "No tie-breaker could be determined for this query, so its rows would have no unique " +
                    "order to page by. Declare one on the table's sortFieldRegistry, or pass it to " +
                    "paginated(tieBreaker = ...)."
            )
        }

        tieBreaker.forEach { tieBreakerField ->
            val field = checkNotNull(registries.firstNotNullOfOrNull { it.lookupField(tieBreakerField.name) })

            requireNotNullable(field)
            requireProjected(query, field)
        }

        return tieBreaker
    }

    private fun explicitTieBreaker(
        registries: List<SortFieldRegistry>,
        columns: List<Column<*>>
    ): List<TieBreakerField> = columns.map { column ->
        val field = fieldFor(registries, column)
            ?: throw InvalidSortException(
                "Column '${column.qualifiedName}' cannot be used as a tie-breaker " +
                    "because it is not registered as a sort field."
            )

        TieBreakerField(field.qualifiedName)
    }

    /**
     * A grouped query returns one row per distinct combination of its grouping columns, so those
     * columns are what makes a row unique, and the tables' own tie-breakers say nothing about it.
     *
     * Keeping only the tie-breakers that also happen to be grouping columns would be wrong in both
     * directions: grouping by a non-key column leaves nothing at all, and grouping by a key plus a
     * column the key does not determine keeps just the key, which repeats across groups and would
     * skip rows. The grouping columns a grouped key determines are left out, see [GroupingColumns].
     */
    private fun groupingTieBreaker(
        registries: List<SortFieldRegistry>,
        groupedBy: List<Expression<*>>
    ): List<TieBreakerField> {
        val needed = GroupingColumns(registries, groupedBy).needed()

        return needed.map { grouped ->
            val field = fieldFor(registries, grouped)
                ?: throw InvalidSortException(
                    "This query groups by '${describe(grouped)}', which is not registered as a sort " +
                        "field. A grouped query can only be paged on its grouping columns, because that " +
                        "is what makes a row unique. Register it, or pass a tie-breaker to " +
                        "paginated(tieBreaker = ...)."
                )

            TieBreakerField(field.qualifiedName)
        }
    }

    /**
     * Uses the participating registries' tie-breakers, in join order. A joined table adds rows to the
     * result, so its key is needed to tell those rows apart, unless the joins determine it, see
     * [JoinedKeys].
     */
    private fun keysTieBreaker(
        query: Query,
        registries: List<SortFieldRegistry>,
        optionalTables: Set<Table>
    ): List<TieBreakerField> {
        val untracked = query.sides().filter { it.sortFieldRegistryOrNull() == null }

        if (untracked.isNotEmpty()) {
            throw InvalidSortException(
                "Cannot derive a tie-breaker because ${untracked.joinToString { it.tableName }} " +
                    "contributes no sort field registry. Pass it to paginated(tieBreaker = ...)."
            )
        }

        val columnEqualities = JoinedTables.of(query.set.source).columnEqualities
        val needed = JoinedKeys(registries, columnEqualities, optionalTables).needed()

        return needed.flatMap { it.tieBreaker }.distinctBy { it.name }
    }

    /** Returns the first registered sort field whose column is [expression], or null. */
    private fun fieldFor(registries: List<SortFieldRegistry>, expression: Expression<*>): SortField<*>? =
        registries.firstNotNullOfOrNull { registry -> registry.fields.firstOrNull { it.column == expression } }

    private fun requireNotNullable(field: SortField<*>) {
        if (!field.reference.isNullable) return

        throw InvalidSortException(
            "Tie-breaker field '${field.qualifiedName}' is nullable, so rows sharing a null value in " +
                "it are ordered by nothing and paging could skip or repeat them. Pass a non-nullable " +
                "column to paginated(tieBreaker = ...)."
        )
    }

    private fun requireProjected(query: Query, field: SortField<*>) {
        if (query.set.fields.filterIsInstance<Column<*>>().any { it == field.column }) return

        throw InvalidSortException(
            "Tie-breaker field '${field.qualifiedName}' is not part of this query's projection, so it " +
                "cannot be read back into a cursor. Select the column, or pass a different " +
                "tie-breaker to paginated(tieBreaker = ...)."
        )
    }

    /** Grouping is not limited to columns, and an expression has no name to report. */
    private fun describe(expression: Expression<*>): String =
        if (expression is Column<*>) expression.qualifiedName else expression.toString()
}
