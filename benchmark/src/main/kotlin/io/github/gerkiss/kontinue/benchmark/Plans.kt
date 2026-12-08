package io.github.gerkiss.kontinue.benchmark

import org.jetbrains.exposed.v1.core.IColumnType
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.core.statements.StatementContext
import org.jetbrains.exposed.v1.core.statements.StatementInterceptor
import org.jetbrains.exposed.v1.core.statements.StatementResult
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.statements.jdbc.JdbcResult

/** How the database reads the rows of a page, as its plan for the page's query shows. */
internal enum class Plan(val label: String, val meaning: String) {
    SEEK("seek", "jumps into the index at the cursor and reads on in order"),
    PARTIAL_SEEK(
        "partial seek",
        "jumps into the index at the cursor's first sort value and reads on in order, skipping the rows " +
            "of that value before the cursor"
    ),
    SCAN("scan", "reads the index in order from its start, skipping the rows before the page"),
    SORT("sort", "sorts the rows")
}

/** An argument of a query: the type it is written with, and its value. */
internal typealias Argument = Pair<IColumnType<*>, Any?>

/** A query as the database ran it: [sql], with a `?` for each of [arguments], bound to them in order. */
internal class RanQuery(val sql: String, val arguments: List<Argument>) {

    /** [sql] with its placeholders numbered `$1`, `$2` and on, the way PostgreSQL writes them in a prepared statement. */
    val numberedSql: String
        get() {
            var number = 0
            return Regex("""'(?:[^']|'')*'|\?""").replace(sql) { if (it.value == "?") "\$${++number}" else it.value }
        }

    /** [arguments] written out as SQL literals. */
    val literals: List<String>
        get() = arguments.map { (type, value) ->
            @Suppress("UNCHECKED_CAST")
            (type as IColumnType<Any>).valueToString(value)
        }
}

/** Runs statements for a [Dialect] that asks for a plan. */
internal fun interface StatementRunner {

    /**
     * Runs [sql] with [arguments] bound to its placeholders, and returns the rows it answers with, each
     * as its columns joined by a space; none for a statement that answers with no rows.
     */
    fun rows(sql: String, arguments: List<Argument>): List<String>
}

/** Keeps the last statement the transaction ran, with the arguments it was bound to. */
private class LastStatement : StatementInterceptor {
    var context: StatementContext? = null
        private set

    override fun beforeExecution(transaction: Transaction, context: StatementContext) {
        this.context = context
    }
}

/**
 * Returns how the last statement [fetch] runs reads the rows of a page of [case], as [dialect] asks
 * for its plan and reads it.
 */
internal fun JdbcTransaction.planOf(dialect: Dialect, case: Case, fetch: () -> Any): Plan {
    val last = LastStatement()
    registerInterceptor(last)
    try {
        fetch()
    } finally {
        unregisterInterceptor(last)
    }

    val context = checkNotNull(last.context) { "The fetch ran no statement." }
    val plan = dialect.explain(RanQuery(context.sql(this), context.args.toList())) { sql, arguments ->
        rows(sql, arguments)
    }

    return dialect.readPlan(plan, case.order.last().column.name)
}

private fun JdbcTransaction.rows(sql: String, arguments: List<Argument>): List<String> {
    val statement = connection.prepareStatement(sql, false)
    try {
        // exec(sql, args) would mark the column types of the arguments nullable, the table's own ones included.
        statement.fillParameters(arguments)
        val answer = statement.executeMultiple().firstOrNull() as? StatementResult.Object ?: return emptyList()
        val result = (answer.resultSet as JdbcResult).result

        return buildList {
            while (result.next()) {
                add((1..result.metaData.columnCount).joinToString(" ") { result.getString(it).orEmpty() })
            }
        }
    } finally {
        statement.closeIfPossible()
    }
}
