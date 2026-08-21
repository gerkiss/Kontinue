package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import org.jetbrains.exposed.v1.core.Alias
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Query

/**
 * The tables this query reads from, in join order, with an alias kept apart from the table it
 * aliases.
 *
 * [Query.targets] resolves an alias back to its underlying table, which would make both halves of
 * a self-join look like the same side and collapse their keys into one. The source's columns carry
 * the alias, so the sides are taken from there instead.
 */
internal fun Query.sides(): List<Table> = set.source.columns.map { it.table }.distinct()

/** The registries of this query's sides, in join order. Sides without one are left out. */
internal fun Query.sortFieldRegistries(): List<SortFieldRegistry> =
    sides().mapNotNull { it.sortFieldRegistryOrNull() }

/** Null for a table that declares no registry, and for an alias of such a table. */
internal fun Table.sortFieldRegistryOrNull(): SortFieldRegistry? = when (this) {
    is SortableTable -> registry
    is Alias<*> -> (delegate as? SortableTable)?.registry?.rebasedOn(this)
    else -> null
}

/**
 * Re-points every field of this registry at [alias], so that the qualified names carry the alias
 * rather than the table behind it. That is what tells `books.id` and `other_books.id` apart, both
 * in an ORDER BY and in a cursor.
 */
private fun SortFieldRegistry.rebasedOn(alias: Alias<*>): SortFieldRegistry {
    val rebased = fields.associateWith { it.rebasedOn(alias) }

    return SortFieldRegistry(
        fields = rebased.values.toList(),
        tieBreaker = tieBreaker.map { component ->
            val field = lookupField(component.name) ?: return@map component
            component.copy(name = rebased.getValue(field).qualifiedName)
        }
    )
}

/** The type argument is a placeholder, as in [sortFieldForErasedColumn]. */
@Suppress("UNCHECKED_CAST")
private fun SortField<*>.rebasedOn(alias: Alias<*>): SortField<*> =
    (this as SortField<Int>).rebase(alias)

/**
 * The aliased column keeps the original's column type, which is the only thing the value mappers
 * read, so an aliased field encodes and decodes cursor values exactly like the field it came from.
 * Only the table it belongs to differs, and Exposed compares columns by table and name, so the
 * rebased column still resolves against the row the query returns.
 */
@Suppress("UNCHECKED_CAST")
private fun <T : Comparable<T>> SortField<T>.rebase(alias: Alias<*>): SortField<T> {
    val column = reference.exposedColumnReference().column
    val aliased = Column(alias, column.name, column.columnType) as Column<T?>
    val mapper = (valueMapper as ColumnBoundValueMapper<T>).mapper

    return copy(
        reference = ColumnReference.from(aliased),
        valueMapper = ColumnBoundValueMapper(aliased, mapper),
        table = alias.alias
    )
}
