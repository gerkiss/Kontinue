package io.github.gerkiss.kontinue.exposed

import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ColumnSet
import org.jetbrains.exposed.v1.core.Join
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.QueryAlias
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias

/**
 * What the joins of a query's source say about its tables, read in one pass over the source.
 *
 * Exposed keeps the parts of a join internal, so they are read reflectively. When they cannot be
 * read, every table of that join counts as optional and its `ON` clauses set no columns equal, which
 * keeps the pages correct at the cost of null handling and tie-breaker columns the query may not need.
 */
internal class JoinedTables private constructor(
    /**
     * The tables a result row can lack: the table a LEFT join adds, every table before a RIGHT join,
     * and both sides of a FULL join. A nested join or a subquery adds the optional tables inside it,
     * and all of its tables when it is itself joined as optional.
     */
    val optionalTables: Set<Table>,
    /**
     * The column pairs the `ON` clauses set equal, nested joins included. A condition on anything but
     * two columns, a CROSS join, which Exposed renders without its conditions, and the joins inside a
     * subquery add none.
     */
    val columnEqualities: List<Pair<Column<*>, Column<*>>>
) {
    companion object {
        private val NONE = JoinedTables(emptySet(), emptyList())

        /** Reads the joins of [source]. */
        fun of(source: ColumnSet): JoinedTables = when (source) {
            is Join -> ofJoin(source)
            is QueryAlias -> ofSubquery(source)
            else -> NONE
        }

        private fun ofSubquery(subquery: QueryAlias): JoinedTables {
            val inside = of(subquery.query.set.source)
            return JoinedTables(inside.optionalTables.mapTo(mutableSetOf()) { it.alias(subquery.alias) }, emptyList())
        }

        private fun ofJoin(join: Join): JoinedTables {
            val parts = JoinedParts.of(join) ?: return JoinedTables(join.sides().toSet(), emptyList())
            val first = of(join.table)
            val tablesBefore = join.table.sides().toMutableSet()
            val optionalTables = first.optionalTables.toMutableSet()
            val columnEqualities = first.columnEqualities.toMutableList()

            parts.forEach { part ->
                val partTables = part.columnSet.sides()
                val inside = of(part.columnSet)

                optionalTables += when (part.type) {
                    JoinType.LEFT -> partTables
                    JoinType.RIGHT -> tablesBefore
                    JoinType.FULL -> tablesBefore + partTables
                    JoinType.INNER, JoinType.CROSS -> emptySet()
                }
                optionalTables += inside.optionalTables
                columnEqualities += inside.columnEqualities
                if (part.type != JoinType.CROSS) columnEqualities += part.columnPairs
                tablesBefore += partTables
            }

            return JoinedTables(optionalTables, columnEqualities)
        }
    }
}

/**
 * One part of a [Join]: how it is joined, what it joins, and the column pairs its `ON` clause sets
 * equal. A condition on anything but two columns is left out.
 */
internal class JoinedPart(
    val type: JoinType,
    val columnSet: ColumnSet,
    val columnPairs: List<Pair<Column<*>, Column<*>>>
)

/** Reads the parts of a [Join], which exposed-core keeps in its internal `joinParts` property. */
internal object JoinedParts {

    /** The JVM name Kotlin gives the getter of an internal property: the module's name is appended. */
    private const val JOIN_PARTS_GETTER = "getJoinParts\$exposed_core"

    /** Returns the parts of [join] in join order, or null when they cannot be read. */
    fun of(join: Join): List<JoinedPart>? = runCatching { read(join) }.getOrNull()

    private fun read(join: Join): List<JoinedPart> {
        val parts = join.callGetter(JOIN_PARTS_GETTER) as List<*>

        return parts.map {
            val part = checkNotNull(it)
            val type = part.callGetter("getJoinType") as JoinType
            val columnSet = part.callGetter("getJoinPart") as ColumnSet
            val conditions = part.callGetter("getConditions") as List<*>

            JoinedPart(
                type = type,
                columnSet = columnSet,
                columnPairs = conditions.mapNotNull { condition ->
                    val (left, right) = checkNotNull(condition) as Pair<*, *>
                    if (left is Column<*> && right is Column<*>) left to right else null
                }
            )
        }
    }

    private fun Any.callGetter(name: String): Any? = javaClass.getMethod(name).invoke(this)
}
