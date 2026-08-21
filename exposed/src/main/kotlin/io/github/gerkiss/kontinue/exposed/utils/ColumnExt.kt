package io.github.gerkiss.kontinue.exposed.utils

import org.jetbrains.exposed.v1.core.Column

/**
 * The column's name in the same "table.column" form the library uses to identify sort fields.
 * For an aliased column the table part is the alias, which is what tells the two sides of a
 * self-join apart.
 */
internal val Column<*>.qualifiedName: String get() = "${table.tableName}.$name"
