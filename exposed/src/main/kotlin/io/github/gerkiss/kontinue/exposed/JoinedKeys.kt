package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortFieldRegistry
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table

/**
 * Decides which keys of a join query's tables are needed to tell its rows apart.
 *
 * A key is determined when every one of its columns is set equal, in an `ON` clause, to a column of a
 * table that every row holds and whose row is known: a table whose key is needed, or one whose key is
 * determined in turn. A row of that table then matches at most one row of the key's table, so the key
 * adds nothing to what makes the row unique. This is the functional dependency that grouping relies on
 * too. A book joined with its author appears once per book, so the author's key is not needed; a book
 * joined with its reviews appears once per review, so the book's key is not needed instead.
 *
 * What is needed is one key for each group of tables that no table outside the group determines,
 * whatever the order of the joins. The keys are checked from the last joined to the first, so that of
 * the tables in such a group, the one joined first keeps its key.
 */
internal class JoinedKeys(
    registries: List<SortFieldRegistry>,
    private val columnEqualities: List<Pair<Column<*>, Column<*>>>,
    private val optionalTables: Set<Table>
) {
    private val keys = registries.map { Key(it, it.keyColumns()) }

    /** Returns the registries whose key is needed, in join order. */
    fun needed(): List<SortFieldRegistry> {
        val needed = keys.toMutableList()

        keys.asReversed().forEach { key ->
            if (key in determinedBy(needed - key)) needed -= key
        }

        return needed.map { it.registry }
    }

    /** Returns the keys the rows of [known] determine, directly or through a key determined before, and [known]. */
    private fun determinedBy(known: List<Key>): Set<Key> {
        val determined = known.toMutableSet()

        do {
            val tablesEveryRowHolds = determined.flatMap { it.tables }.toSet() - optionalTables
            val newlyDetermined = keys.filter { it !in determined && it.isDeterminedBy(tablesEveryRowHolds) }
            determined += newlyDetermined
        } while (newlyDetermined.isNotEmpty())

        return determined
    }

    private fun Key.isDeterminedBy(tables: Set<Table>): Boolean =
        columns.all { it.isSetEqualToAColumnOf(tables) }

    private fun Column<*>.isSetEqualToAColumnOf(tables: Set<Table>): Boolean =
        columnEqualities.any { (left, right) ->
            (left == this && right.table in tables) || (right == this && left.table in tables)
        }

    private class Key(val registry: SortFieldRegistry, val columns: List<Column<*>>) {
        val tables: List<Table> get() = columns.map { it.table }
    }
}
