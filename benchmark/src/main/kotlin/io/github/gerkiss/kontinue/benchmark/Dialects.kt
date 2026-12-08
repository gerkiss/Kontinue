package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder

/**
 * The SQL that differs between the databases: generating rows, settling a table before it is timed,
 * asking for a query's plan and reading it, and the few expressions they spell differently. Everything
 * a [Fill] writes is built from these, so a fill is written once for every database.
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

    /** Returns the plan [query] runs with, as the database writes it, asking for it through [database]. */
    fun explain(query: RanQuery, database: StatementRunner): String

    /**
     * Returns how [plan], what [explain] answered, reads the rows of a page ordered last by the column
     * [lastColumn]. Whether it seeks is read from the first table the plan reads, the one the page is
     * ordered by, and it seeks to the cursor when its condition there takes in [lastColumn].
     */
    fun readPlan(plan: String, lastColumn: String): Plan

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

/** Returns the plan text the statement [explain] answers with, given the arguments of [query]. */
private fun StatementRunner.explainBound(explain: String, query: RanQuery): String =
    rows("$explain ${query.sql}", query.arguments).joinToString("\n")

/**
 * Returns the seek a plan makes when it reads the index from where [condition] starts it: at the cursor
 * when the condition takes in [lastColumn], the last column of the order, otherwise at the cursor's
 * first sort value.
 */
private fun seekBy(condition: String, lastColumn: String): Plan {
    val mentioned = Regex("""\b${Regex.escape(lastColumn)}\b""", RegexOption.IGNORE_CASE).containsMatchIn(condition)

    return if (mentioned) Plan.SEEK else Plan.PARTIAL_SEEK
}

private object H2Dialect : Dialect {
    override fun insertSeries(table: String, columns: List<String>, values: List<String>, rows: Int): List<String> =
        listOf(
            "INSERT INTO $table (${columns.joinToString()}) SELECT ${values.joinToString()} FROM SYSTEM_RANGE(1, $rows)"
        )

    override fun settle(table: String): String = "ANALYZE"

    override fun explain(query: RanQuery, database: StatementRunner): String = database.explainBound("EXPLAIN", query)

    /** The first table comment names the index read, followed by the condition it starts at, if any. */
    override fun readPlan(plan: String, lastColumn: String): Plan {
        val access = Regex("""/\* (.*?) \*/""", RegexOption.DOT_MATCHES_ALL).find(plan)?.groupValues?.get(1)
        val condition = access?.substringAfter(": ", missingDelimiterValue = "").orEmpty()

        return when {
            "/* index sorted */" !in plan -> Plan.SORT
            condition.isNotEmpty() -> seekBy(condition, lastColumn)
            else -> Plan.SCAN
        }
    }

    override fun zeroPadded(value: String, width: Int): String = "LPAD(CAST($value AS VARCHAR), $width, '0')"
}

/** How many times PostgreSQL plans a prepared statement for its values before it may keep a generic plan. */
private const val PLANS_FOR_THE_VALUES = 5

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

    /**
     * Asks for the plan of the query as a prepared statement run a few times over, the way the driver
     * runs it: PostgreSQL plans a prepared statement for its values the first five times it runs, and
     * may then keep a generic plan for any values. The driver prepares a statement on the server from
     * its fifth run on, so most of the timed calls run with that later plan, which `EXPLAIN` alone,
     * planning for the values, does not show.
     */
    override fun explain(query: RanQuery, database: StatementRunner): String {
        val values = query.literals.takeIf { it.isNotEmpty() }?.joinToString(prefix = "(", postfix = ")").orEmpty()

        database.rows("PREPARE kontinue_plan AS ${query.numberedSql}", emptyList())
        repeat(PLANS_FOR_THE_VALUES) { database.rows("EXECUTE kontinue_plan$values", emptyList()) }
        val plan = database.rows("EXPLAIN EXECUTE kontinue_plan$values", emptyList())
        database.rows("DEALLOCATE kontinue_plan", emptyList())

        return plan.joinToString("\n")
    }

    /** The lines under the first scan node, up to the next node, are that scan's details. */
    override fun readPlan(plan: String, lastColumn: String): Plan {
        val lines = plan.lines()
        val scan = lines.indexOfFirst { "Scan" in it }
        val condition = lines.drop(scan + 1).takeWhile { "->" !in it }.firstOrNull { "Index Cond:" in it }

        return when {
            lines.any { "Sort Key:" in it } -> Plan.SORT
            scan >= 0 && condition != null -> seekBy(condition, lastColumn)
            else -> Plan.SCAN
        }
    }

    override fun zeroPadded(value: String, width: Int): String = "lpad(($value)::text, $width, '0')"
}

private object MySqlDialect : Dialect {
    override fun insertSeries(table: String, columns: List<String>, values: List<String>, rows: Int): List<String> =
        listOf(
            "SET SESSION cte_max_recursion_depth = $rows",
            "INSERT INTO $table (${columns.joinToString()}) ${recursiveSeries(rows, values)}"
        )

    override fun settle(table: String): String = "ANALYZE TABLE $table"

    override fun explain(query: RanQuery, database: StatementRunner): String =
        database.explainBound("EXPLAIN FORMAT=TREE", query)

    /** A range scan names the ranges it reads after `over`. */
    override fun readPlan(plan: String, lastColumn: String): Plan {
        val access = plan.lines().firstOrNull { Regex("""-> .*\b(scan|lookup) on """).containsMatchIn(it) }

        return when {
            "-> Sort" in plan -> Plan.SORT
            access != null && "range scan" in access -> seekBy(access.substringAfter(" over "), lastColumn)
            else -> Plan.SCAN
        }
    }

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

    override fun explain(query: RanQuery, database: StatementRunner): String =
        database.explainBound("EXPLAIN QUERY PLAN", query)

    /** A search names the columns it starts at in parentheses after the index. */
    override fun readPlan(plan: String, lastColumn: String): Plan {
        val access = plan.lines().firstOrNull { Regex("""\b(SCAN|SEARCH) """).containsMatchIn(it) }

        return when {
            "USE TEMP B-TREE FOR" in plan -> Plan.SORT
            access != null && "SEARCH " in access -> seekBy(access.substringAfter("(", ""), lastColumn)
            else -> Plan.SCAN
        }
    }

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
