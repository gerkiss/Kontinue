package io.github.gerkiss.kontinue.benchmark

import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection

/** The median time, in milliseconds, of fetching one page with one approach, and the plan its query ran with. */
internal class Reading(val millis: Double, val plan: Plan)

/** What fetching one page read with each approach, in the order of the approaches. */
internal class Measurement(val page: Int, val readings: List<Reading>)

internal class CaseResult(val title: String, val measurements: List<Measurement>)

internal class DatabaseResult(val label: String, val cases: List<CaseResult>)

private class Timed(val ms: Double, val rows: List<ResultRow>)

private const val NANOS_PER_MILLI = 1_000_000.0

/**
 * Times every case of [suites] with every one of [approaches], on every database [config] enables.
 *
 * Each case gets its suite's tables created and loaded afresh, its own index, and the tables settled,
 * so that no case meets a table an earlier one has worked on. Every approach has to return the rows
 * the first one does, or the run stops, so a time is only ever reported for the right page. After the
 * timing, each approach's query is explained once, so the report can say how the page was read.
 */
internal class BenchmarkRunner(
    private val config: BenchmarkConfig,
    private val suites: List<Suite>,
    private val approaches: List<Approach>,
    private val log: (String) -> Unit = ::println
) {

    fun run(): List<DatabaseResult> = config.databases.map { run(it) }

    private fun run(settings: DatabaseSettings): DatabaseResult {
        val database = Database.connect(
            url = settings.url,
            user = settings.user.orEmpty(),
            password = settings.password.orEmpty()
        )
        val engine = settings.engine.displayName
        val dialect = settings.engine.dialect()

        val results = suites.flatMap { suite ->
            suite.cases.map { case ->
                log("$engine: ${case.title}, loading ${config.rows} rows")
                try {
                    prepare(database, dialect, suite, case)
                    CaseResult(case.title, measureAll(database, dialect, case))
                } finally {
                    // One case at a time, so an in-memory database never holds more than one case's tables.
                    if (config.cleanup) drop(database, suite)
                }
            }
        }

        return DatabaseResult("$engine ${productVersion(database)}", results)
    }

    private fun prepare(database: Database, dialect: Dialect, suite: Suite, case: Case) {
        transaction(database) {
            suite.tables.reversed().forEach { SchemaUtils.drop(it) }
            suite.tables.forEach { SchemaUtils.create(it) }
            suite.tables.forEach { table -> table.load(dialect, config.rows).forEach { exec(it) } }
            exec(case.createIndex(dialect))
            suite.tables.map { dialect.settle(it.tableName) }.distinct().forEach { standalone(it) }
        }
    }

    private fun drop(database: Database, suite: Suite) {
        transaction(database) { suite.tables.reversed().forEach { SchemaUtils.drop(it) } }
    }

    private fun measureAll(database: Database, dialect: Dialect, case: Case): List<Measurement> =
        case.depths.offsets(config.rows, config.pageSize).map { offset ->
            transaction(database) { measure(dialect, case, offset) }
        }

    private fun JdbcTransaction.measure(dialect: Dialect, case: Case, offset: Int): Measurement {
        val fetches = approaches.map { it.prepare(case, offset, config.pageSize) }
        val timings = fetches.map(::timed)
        val expected = timings.first().rows.map(case::identityOf)

        approaches.zip(timings).drop(1).forEach { (approach, timing) ->
            check(timing.rows.map(case::identityOf) == expected) {
                "${case.title}: ${approach.label} at offset $offset does not return the rows " +
                    "${approaches.first().label} does."
            }
        }

        val readings = fetches.zip(timings) { fetch, timing -> Reading(timing.ms, planOf(dialect, case, fetch)) }

        return Measurement(offset / config.pageSize + 1, readings)
    }

    /** Runs [block] through the warm-up, then times it, and reports the median with the rows it returned. */
    private fun timed(block: () -> List<ResultRow>): Timed {
        var rows = emptyList<ResultRow>()
        repeat(config.warmup) { rows = block() }

        val times = List(config.iterations) {
            val start = System.nanoTime()
            rows = block()
            (System.nanoTime() - start) / NANOS_PER_MILLI
        }

        return Timed(times.sorted()[times.size / 2], rows)
    }
}

/**
 * Runs [sql] on its own rather than inside the transaction, as `VACUUM` requires, and as the driver sees
 * it, which also suits a statement that answers with a result set.
 */
private fun JdbcTransaction.standalone(sql: String) {
    val jdbc = connection.connection as Connection
    jdbc.autoCommit = true
    try {
        jdbc.createStatement().use { it.execute(sql) }
    } finally {
        jdbc.autoCommit = false
    }
}

/** The version the server reports, without the build date some of them append. */
private fun productVersion(database: Database): String = transaction(database) {
    (connection.connection as Connection).metaData.databaseProductVersion.substringBefore(' ')
}
