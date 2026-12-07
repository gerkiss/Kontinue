package io.github.gerkiss.kontinue.exposed

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Query

/** Reads which tables a result row of a query can lack. */
internal interface OptionalTablesReader {

    /**
     * Returns the tables a result row of [query] can lack, so that their columns read null in that
     * row whatever their type declares.
     */
    fun read(query: Query): Set<Table>
}

/** Reads the type of every join in the query's source, see [JoinedTables.optionalTables]. */
internal class DefaultOptionalTablesReader : OptionalTablesReader {

    override fun read(query: Query): Set<Table> = JoinedTables.of(query.set.source).optionalTables
}
