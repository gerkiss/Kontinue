package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidSortException
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.SortSpec
import io.github.gerkiss.kontinue.core.TieBreakerField
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.jdbc.Query

/**
 * Determines the tie-breaker for one query.
 *
 * The tie-breaker belongs to the query rather than to any single table, because the same tables
 * produce different result grains depending on how they are joined and grouped. When it is not
 * given explicitly, it is derived from the participating registries and then checked against
 * what the query actually selects.
 */
internal fun Query.resolveTieBreaker(
    registries: List<SortFieldRegistry>,
    explicitColumns: List<Column<*>>?
): List<TieBreakerField> {
    val tieBreaker = when {
        explicitColumns != null -> explicitColumns.map { registries.tieBreakerFor(it) }
        else -> deriveTieBreaker(registries)
    }

    if (tieBreaker.isEmpty()) {
        throw InvalidSortException(
            "No tie-breaker could be determined for this query, so pagination would not be " +
                "deterministic. Declare one on the table's sortFieldRegistry, or pass it to " +
                "paginated(tieBreaker = ...)."
        )
    }

    tieBreaker.forEach { component ->
        val field = registries.firstNotNullOfOrNull { it.lookupField(component.name) }
            ?: throw InvalidSortException(
                "Tie-breaker field '${component.name}' is not registered by any of this query's tables"
            )

        requireProjected(field)
    }

    return tieBreaker
}

/**
 * Uses every participating registry's tie-breaker, in join order. A joined table adds rows to the
 * result, so its key is needed to tell those rows apart. For joins that do not fan out this is
 * one column longer than strictly necessary, which is why the explicit override exists.
 */
private fun Query.deriveTieBreaker(registries: List<SortFieldRegistry>): List<TieBreakerField> {
    val untracked = targets.filter { it !is SortableTable }

    if (untracked.isNotEmpty()) {
        throw InvalidSortException(
            "Cannot derive a tie-breaker because ${untracked.joinToString { it.tableName }} " +
                "contributes no sort field registry. Pass it to paginated(tieBreaker = ...)."
        )
    }

    val derived = registries.flatMap { it.tieBreaker }.distinctBy { it.name }

    if (groupedByColumns.isEmpty()) return derived

    // One row per group, so only the grouping columns can tell rows apart.
    return derived.filter { component ->
        val field = registries.firstNotNullOfOrNull { it.lookupField(component.name) } ?: return@filter false
        groupedByColumns.containsColumnOf(field)
    }
}

private fun List<SortFieldRegistry>.tieBreakerFor(column: Column<*>): TieBreakerField {
    val field = firstNotNullOfOrNull { registry -> registry.fields.firstOrNull { it.matches(column) } }
        ?: throw InvalidSortException(
            "Column '${column.table.tableName}.${column.name}' cannot be used as a tie-breaker " +
                "because it is not registered as a sort field"
        )

    return TieBreakerField(field.qualifiedName)
}

private fun Query.requireProjected(field: SortField<*>) {
    if (set.fields.containsColumnOf(field)) return

    throw InvalidSortException(
        "Tie-breaker field '${field.qualifiedName}' is not part of this query's projection, so it " +
            "cannot be read back into a cursor. Select the column, or pass a different " +
            "tie-breaker to paginated(tieBreaker = ...)."
    )
}

/**
 * Rewrites client sort names to qualified names so that a field is identified the same way no
 * matter whether the client spelled it "id" or "books.id". Unknown names are left alone for the
 * unsupported sort field policy to deal with.
 */
internal fun List<SortFieldRegistry>.qualifySorts(sorts: List<SortSpec>): List<SortSpec> = sorts.map { sort ->
    val field = firstNotNullOfOrNull { it.lookupField(sort.field) } ?: return@map sort
    sort.copy(field = field.qualifiedName)
}

/** Null for references that are not backed by a column, which cannot come from this module. */
private val SortField<*>.column: Column<*>?
    get() = (reference as? ColumnReference<*>)?.column

private fun SortField<*>.matches(other: Column<*>): Boolean = column == other

private fun List<Expression<*>>.containsColumnOf(field: SortField<*>): Boolean {
    val column = field.column ?: return false
    return filterIsInstance<Column<*>>().any { it == column }
}
