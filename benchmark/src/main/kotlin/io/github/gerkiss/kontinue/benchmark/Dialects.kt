package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder

/** What the second column of a benchmark table holds. */
internal enum class Fill {

    /** Text that repeats once, so the order has ties but almost every value is its own. */
    TITLE,

    /** One of three letters, each held by a third of the rows, so the order has huge ties. */
    STATUS,

    /** Like [TITLE], except that every fifth row holds null. */
    NULLABLE_TITLE
}

/** The SQL that differs between the databases: loading rows and refreshing statistics. */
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
}

private const val NULL_EVERY = 5

/** [title] in four rows of five, and null in the fifth. */
private fun nullableTitle(title: String): String = "CASE WHEN MOD(x, $NULL_EVERY) = 0 THEN NULL ELSE $title END"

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
            Fill.NULLABLE_TITLE -> nullableTitle("'title_' || LPAD(CAST(x / 2 AS VARCHAR), 7, '0')")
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
            Fill.NULLABLE_TITLE -> nullableTitle("'title_' || lpad((x / 2)::text, 7, '0')")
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
            Fill.NULLABLE_TITLE -> nullableTitle("CONCAT('title_', LPAD(FLOOR(x / 2), 7, '0'))")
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

internal fun Engine.dialect(): Dialect = when (this) {
    Engine.H2 -> H2Dialect
    Engine.POSTGRESQL -> PostgreSqlDialect
    Engine.MYSQL -> MySqlDialect
}
