package io.github.gerkiss.kontinue.exposed.utils

import org.jetbrains.exposed.v1.core.vendors.DatabaseDialect
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLDialect
import org.jetbrains.exposed.v1.core.vendors.SQLiteDialect

/**
 * Returns whether the database starts an index scan from a row value comparison. PostgreSQL and
 * SQLite do. H2 evaluates one only as a filter, and MySQL already scans the cursor's condition as
 * index ranges of its own, so neither gains from it.
 */
internal fun DatabaseDialect.seeksOnRowValues(): Boolean = this is PostgreSQLDialect || this is SQLiteDialect
