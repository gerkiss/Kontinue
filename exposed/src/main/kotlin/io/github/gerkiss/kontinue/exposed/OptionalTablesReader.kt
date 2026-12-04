package io.github.gerkiss.kontinue.exposed

import org.jetbrains.exposed.v1.core.ColumnSet
import org.jetbrains.exposed.v1.core.Join
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.QueryAlias
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.jdbc.Query

/** Reads which tables a result row of a query can lack. */
internal interface OptionalTablesReader {

    /**
     * Returns the tables a result row of [query] can lack, so that their columns read null in that
     * row whatever their type declares.
     */
    fun read(query: Query): Set<Table>
}

/**
 * Reads the type of every join in the query's source: the table a LEFT join adds, every table before
 * a RIGHT join, and both sides of a FULL join are optional. A nested join or a subquery adds the
 * optional tables inside it, and all of its tables when it is itself joined as optional.
 *
 * Exposed keeps the type of each join internal, so it is read reflectively. When it cannot be read,
 * every table of the join counts as optional, which keeps the pages correct at the cost of null
 * handling the query may not need.
 */
internal class DefaultOptionalTablesReader : OptionalTablesReader {

    override fun read(query: Query): Set<Table> = query.set.source.optionalTables()
}

private fun ColumnSet.optionalTables(): Set<Table> = when (this) {
    is Join -> optionalTables()
    is QueryAlias -> query.set.source.optionalTables().mapTo(mutableSetOf()) { it.alias(alias) }
    else -> emptySet()
}

private fun Join.optionalTables(): Set<Table> {
    val parts = JoinedParts.of(this) ?: return sides().toSet()
    val tablesBefore = table.sides().toMutableSet()
    val optional = table.optionalTables().toMutableSet()

    parts.forEach { part ->
        val partTables = part.columnSet.sides()

        optional += when (part.type) {
            JoinType.LEFT -> partTables
            JoinType.RIGHT -> tablesBefore
            JoinType.FULL -> tablesBefore + partTables
            JoinType.INNER, JoinType.CROSS -> emptySet()
        }
        optional += part.columnSet.optionalTables()
        tablesBefore += partTables
    }

    return optional
}

/** One part of a [Join]: how it is joined, and what it joins. */
private class JoinedPart(val type: JoinType, val columnSet: ColumnSet)

/** Reads the parts of a [Join], which exposed-core keeps in its internal `joinParts` property. */
private object JoinedParts {

    /** The JVM name Kotlin gives the getter of an internal property: the module's name is appended. */
    private const val JOIN_PARTS_GETTER = "getJoinParts\$exposed_core"

    /** Returns the parts of [join] in join order, or null when they cannot be read. */
    fun of(join: Join): List<JoinedPart>? = runCatching { read(join) }.getOrNull()

    private fun read(join: Join): List<JoinedPart> {
        val parts = join.callGetter(JOIN_PARTS_GETTER) as List<*>

        return parts.map {
            val part = checkNotNull(it)

            JoinedPart(
                type = part.callGetter("getJoinType") as JoinType,
                columnSet = part.callGetter("getJoinPart") as ColumnSet
            )
        }
    }

    private fun Any.callGetter(name: String): Any? = javaClass.getMethod(name).invoke(this)
}
