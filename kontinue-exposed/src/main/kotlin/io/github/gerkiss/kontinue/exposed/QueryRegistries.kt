package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import org.jetbrains.exposed.v1.core.Alias
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ColumnSet
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Query

/**
 * Returns the tables this query reads from, in join order, with an alias kept apart from the table it
 * aliases.
 *
 * [Query.targets] resolves an alias back to its underlying table, which would make both halves of
 * a self-join look like the same side and collapse their keys into one. The source's columns carry
 * the alias, so the sides are taken from there instead.
 */
internal fun Query.sides(): List<Table> = set.source.sides()

/**
 * Returns the tables this column set reads from, in join order, with an alias kept apart from the
 * table it aliases and a subquery's tables under the subquery's alias.
 */
internal fun ColumnSet.sides(): List<Table> = columns.map { it.table }.distinct()

/** Returns the registries of this query's sides, in join order. Sides without one are left out. */
internal fun Query.sortFieldRegistries(): List<SortFieldRegistry> =
    sides().mapNotNull { it.sortFieldRegistryOrNull() }

/** Returns the fields of this registry's tie-breaker. */
private fun SortFieldRegistry.tieBreakerFields(): List<SortField<*>> =
    tieBreaker.map { checkNotNull(lookupField(it.name)) }

/** Returns the columns of this registry's tie-breaker. */
internal fun SortFieldRegistry.keyColumns(): List<Column<*>> = tieBreakerFields().map { it.column }

/**
 * Returns these registries with every field whose column belongs to one of [tables] made nullable,
 * for a query whose rows can lack those tables.
 *
 * The copies carry no tie-breaker, because a registry rejects a nullable one as it is built. The
 * tie-breaker is decided on the registries as declared.
 */
internal fun List<SortFieldRegistry>.withNullableFieldsIn(tables: Set<Table>): List<SortFieldRegistry> =
    map { registry ->
        SortFieldRegistry(fields = registry.fields.map { if (it.column.table in tables) it.asNullable() else it })
    }

private fun <T : Comparable<T>> SortField<T>.asNullable(): SortField<T> =
    copy(reference = reference.exposedColumnReference().asNullable())

/** Returns this table's registry, or null for a table that declares none and for an alias of such a table. */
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
    val rebased = fields.associateWith { it.rebase(alias) }

    return SortFieldRegistry(
        fields = rebased.values.toList(),
        tieBreaker = tieBreaker.map { tieBreakerField ->
            val field = checkNotNull(lookupField(tieBreakerField.name))
            tieBreakerField.copy(name = rebased.getValue(field).qualifiedName)
        }
    )
}

/**
 * The rebased field carries the original's codec over unchanged, so it encodes and decodes cursor
 * values exactly like the field it came from. Only the table it belongs to differs, and Exposed
 * compares columns by table and name, so the rebased column still resolves against the row the
 * query returns.
 */
@Suppress("UNCHECKED_CAST")
private fun <T : Comparable<T>> SortField<T>.rebase(alias: Alias<*>): SortField<T> {
    val aliased = Column(alias, column.name, column.columnType) as Column<T?>

    return copy(reference = ColumnReference.from(aliased), table = alias.alias)
}
