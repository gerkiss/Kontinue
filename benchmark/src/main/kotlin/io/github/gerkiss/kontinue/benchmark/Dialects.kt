package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder

/**
 * The SQL that differs between the databases: generating rows, settling a table before it is timed,
 * and the few expressions they spell differently. Everything a [Fill] writes is built from
 * these, so a fill is written once for every database.
 */
internal interface Dialect {

    /**
     * Returns the statements that insert one row into [table] for each `x` from 1 to [rows], with
     * [values] going into [columns]. Each value is an expression over `x`.
     */
    fun insertSeries(table: String, columns: List<String>, values: List<String>, rows: Int): List<String>

    /**
     * Returns the statement that settles [table] before it is timed: it refreshes the optimizer's
     * statistics, and does the upkeep the database would otherwise start in the background at a
     * moment of its own, so that every case meets the table in the same state.
     */
    fun settle(table: String): String

    /**
     * Returns what follows a column in an index definition to place its nulls as [order] says, or
     * nothing where the database cannot declare it.
     */
    fun indexNullOrdering(order: NullSortOrder): String = when (order) {
        NullSortOrder.NULLS_FIRST -> " NULLS FIRST"
        NullSortOrder.NULLS_LAST -> " NULLS LAST"
    }

    /** Returns the remainder of [value] divided by [divisor]. */
    fun mod(value: String, divisor: Int): String = "MOD($value, $divisor)"

    /** Returns the whole part of [value] divided by [divisor]. */
    fun quotient(value: String, divisor: Int): String = "$value / $divisor"

    /** Returns [left] and [right] joined as text. */
    fun concat(left: String, right: String): String = "$left || $right"

    /** Returns the integer [value] as text of [width] digits, padded with leading zeros. */
    fun zeroPadded(value: String, width: Int): String
}

/** Returns the rows a recursive common table expression counts out, for databases without a series function. */
private fun recursiveSeries(rows: Int, values: List<String>): String =
    "WITH RECURSIVE s(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM s WHERE x < $rows) " +
        "SELECT ${values.joinToString()} FROM s"

private object H2Dialect : Dialect {
    override fun insertSeries(table: String, columns: List<String>, values: List<String>, rows: Int): List<String> =
        listOf(
            "INSERT INTO $table (${columns.joinToString()}) SELECT ${values.joinToString()} FROM SYSTEM_RANGE(1, $rows)"
        )

    override fun settle(table: String): String = "ANALYZE"

    override fun zeroPadded(value: String, width: Int): String = "LPAD(CAST($value AS VARCHAR), $width, '0')"
}

private object PostgreSqlDialect : Dialect {
    override fun insertSeries(table: String, columns: List<String>, values: List<String>, rows: Int): List<String> =
        listOf(
            "INSERT INTO $table (${columns.joinToString()}) " +
                "SELECT ${values.joinToString()} FROM generate_series(1, $rows) x"
        )

    /**
     * Autovacuum sets the visibility map of a freshly loaded table some time after the load, and an
     * index-only scan reads far fewer pages from then on.
     */
    override fun settle(table: String): String = "VACUUM ANALYZE $table"

    override fun zeroPadded(value: String, width: Int): String = "lpad(($value)::text, $width, '0')"
}

private object MySqlDialect : Dialect {
    override fun insertSeries(table: String, columns: List<String>, values: List<String>, rows: Int): List<String> =
        listOf(
            "SET SESSION cte_max_recursion_depth = $rows",
            "INSERT INTO $table (${columns.joinToString()}) ${recursiveSeries(rows, values)}"
        )

    override fun settle(table: String): String = "ANALYZE TABLE $table"

    /** MySQL has no NULLS FIRST or LAST in an index: a null sorts below every value. */
    override fun indexNullOrdering(order: NullSortOrder): String = ""

    /** MySQL divides integers into a decimal. */
    override fun quotient(value: String, divisor: Int): String = "FLOOR($value / $divisor)"

    /** MySQL reads `||` as a logical OR. */
    override fun concat(left: String, right: String): String = "CONCAT($left, $right)"

    override fun zeroPadded(value: String, width: Int): String = "LPAD($value, $width, '0')"
}

private object SqliteDialect : Dialect {
    override fun insertSeries(table: String, columns: List<String>, values: List<String>, rows: Int): List<String> =
        listOf("INSERT INTO $table (${columns.joinToString()}) ${recursiveSeries(rows, values)}")

    override fun settle(table: String): String = "ANALYZE $table"

    /** SQLite has no NULLS FIRST or LAST in an index: a null sorts below every value. */
    override fun indexNullOrdering(order: NullSortOrder): String = ""

    /** SQLite has no `MOD` function, only the `%` operator. */
    override fun mod(value: String, divisor: Int): String = "($value % $divisor)"

    /** SQLite has no `LPAD`. */
    override fun zeroPadded(value: String, width: Int): String = "printf('%0${width}d', $value)"
}

internal fun Engine.dialect(): Dialect = when (this) {
    Engine.H2 -> H2Dialect
    Engine.POSTGRESQL -> PostgreSqlDialect
    Engine.MYSQL -> MySqlDialect
    Engine.SQLITE -> SqliteDialect
}
