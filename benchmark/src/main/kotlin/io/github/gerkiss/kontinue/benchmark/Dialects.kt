package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder

/** What the second column of a benchmark table holds. */
internal enum class Fill {

    /** Text that repeats once, so the order has ties but almost every value is its own. */
    TITLE,

    /** One of three letters, each held by a third of the rows, so the order has huge ties. */
    STATUS,

    /** Like [TITLE], except that every fifth row holds null. */
    NULLABLE_TITLE,

    /** One of four values, spread across the table, with null in every fifth row, so the order has huge ties. */
    NULLABLE_GRADE
}

/**
 * The SQL that differs between the databases: loading rows, refreshing statistics and the
 * expressions they spell differently.
 */
internal interface Dialect {

    /** Statements that load rows 1..[rows] into [table], its second column filled as [fill] says. */
    fun load(table: String, rows: Int, fill: Fill): List<String>

    /** The statement that refreshes the optimizer's statistics for [table]. */
    fun analyze(table: String): String

    /**
     * What follows a column's direction in an index definition to place its nulls as [order] says, or
     * nothing where the database cannot declare it.
     */
    fun indexNullOrdering(order: NullSortOrder): String = when (order) {
        NullSortOrder.NULLS_FIRST -> " NULLS FIRST"
        NullSortOrder.NULLS_LAST -> " NULLS LAST"
    }

    /** Returns the remainder of [value] divided by [divisor], as this database writes it. */
    fun mod(value: String, divisor: Int): String = "MOD($value, $divisor)"
}

private const val NULL_EVERY = 5

/** Returns [value] in four rows of five, and null in the fifth. */
private fun Dialect.nullable(value: String): String = "CASE WHEN ${mod("x", NULL_EVERY)} = 0 THEN NULL ELSE $value END"

/** How many grades [Fill.NULLABLE_GRADE] spreads its values over, from `grade_1` up. */
private const val GRADES = 4

private const val STATUS_GROUPS = 3

private fun statusExpression(rows: Int): String {
    val group = rows / STATUS_GROUPS

    return "CASE WHEN x <= $group THEN 'A' WHEN x <= ${group * 2} THEN 'B' ELSE 'C' END"
}

private object H2Dialect : Dialect {
    override fun load(table: String, rows: Int, fill: Fill): List<String> {
        val value = when (fill) {
            Fill.TITLE -> "'title_' || LPAD(CAST(x / 2 AS VARCHAR), 7, '0')"
            Fill.STATUS -> statusExpression(rows)
            Fill.NULLABLE_TITLE -> nullable("'title_' || LPAD(CAST(x / 2 AS VARCHAR), 7, '0')")
            Fill.NULLABLE_GRADE -> nullable("'grade_' || (${mod("x", GRADES)} + 1)")
        }

        return listOf("INSERT INTO $table SELECT x, $value FROM SYSTEM_RANGE(1, $rows)")
    }

    override fun analyze(table: String): String = "ANALYZE"
}

private object PostgreSqlDialect : Dialect {
    override fun load(table: String, rows: Int, fill: Fill): List<String> {
        val value = when (fill) {
            Fill.TITLE -> "'title_' || lpad((x / 2)::text, 7, '0')"
            Fill.STATUS -> statusExpression(rows)
            Fill.NULLABLE_TITLE -> nullable("'title_' || lpad((x / 2)::text, 7, '0')")
            Fill.NULLABLE_GRADE -> nullable("'grade_' || (${mod("x", GRADES)} + 1)")
        }

        return listOf("INSERT INTO $table SELECT x, $value FROM generate_series(1, $rows) x")
    }

    override fun analyze(table: String): String = "ANALYZE $table"
}

private object MySqlDialect : Dialect {
    override fun load(table: String, rows: Int, fill: Fill): List<String> {
        val value = when (fill) {
            Fill.TITLE -> "CONCAT('title_', LPAD(FLOOR(x / 2), 7, '0'))"
            Fill.STATUS -> statusExpression(rows)
            Fill.NULLABLE_TITLE -> nullable("CONCAT('title_', LPAD(FLOOR(x / 2), 7, '0'))")
            Fill.NULLABLE_GRADE -> nullable("CONCAT('grade_', ${mod("x", GRADES)} + 1)")
        }

        return listOf(
            "SET SESSION cte_max_recursion_depth = $rows",
            "INSERT INTO $table WITH RECURSIVE s(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM s WHERE x < $rows) " +
                "SELECT x, $value FROM s"
        )
    }

    override fun analyze(table: String): String = "ANALYZE TABLE $table"

    /** MySQL has no NULLS FIRST or LAST in an index: a null sorts below every value. */
    override fun indexNullOrdering(order: NullSortOrder): String = ""
}

private object SqliteDialect : Dialect {
    override fun load(table: String, rows: Int, fill: Fill): List<String> {
        val value = when (fill) {
            Fill.TITLE -> "'title_' || printf('%07d', x / 2)"
            Fill.STATUS -> statusExpression(rows)
            Fill.NULLABLE_TITLE -> nullable("'title_' || printf('%07d', x / 2)")
            Fill.NULLABLE_GRADE -> nullable("'grade_' || (${mod("x", GRADES)} + 1)")
        }

        return listOf(
            "INSERT INTO $table WITH RECURSIVE s(x) AS (SELECT 1 UNION ALL SELECT x + 1 FROM s WHERE x < $rows) " +
                "SELECT x, $value FROM s"
        )
    }

    override fun analyze(table: String): String = "ANALYZE $table"

    /** SQLite has no NULLS FIRST or LAST in an index: a null sorts below every value. */
    override fun indexNullOrdering(order: NullSortOrder): String = ""

    /** SQLite has no `MOD` function, only the `%` operator. */
    override fun mod(value: String, divisor: Int): String = "($value % $divisor)"
}

internal fun Engine.dialect(): Dialect = when (this) {
    Engine.H2 -> H2Dialect
    Engine.POSTGRESQL -> PostgreSqlDialect
    Engine.MYSQL -> MySqlDialect
    Engine.SQLITE -> SqliteDialect
}
