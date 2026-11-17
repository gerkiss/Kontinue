package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.DefaultSortCursorSerializer
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorAnchor
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.exposed.paginated
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection

/** The median time, in milliseconds, of paging to one depth with each of the three approaches. */
internal class Measurement(val page: Int, val offsetMs: Double, val normalMs: Double, val fastMs: Double)

internal class ScenarioResult(val title: String, val measurements: List<Measurement>)

internal class DatabaseResult(val label: String, val scenarios: List<ScenarioResult>)

private class Timed(val ms: Double, val ids: List<Long>)

private const val NANOS_PER_MILLI = 1_000_000.0

/**
 * Pages the benchmark tables three ways, at the same depths: with an OFFSET, and with Kontinue's
 * cursor in its Normal and in its Fast predicate mode. Every approach has to return the rows the
 * OFFSET query does, or the run stops, so a time is only ever reported for the right page.
 */
internal class BenchmarkRunner(private val config: BenchmarkConfig, private val log: (String) -> Unit = ::println) {

    private val normal = Pagination(paginationConfig(PredicateMode.NORMAL))
    private val fast = Pagination(paginationConfig(PredicateMode.FAST))

    fun run(): List<DatabaseResult> = config.databases.map { run(it) }

    private fun paginationConfig(mode: PredicateMode) =
        PaginationConfig(maxPageSize = config.pageSize, predicateMode = mode)

    private fun run(settings: DatabaseSettings): DatabaseResult {
        val database = Database.connect(
            url = settings.url,
            user = settings.user.orEmpty(),
            password = settings.password.orEmpty()
        )

        log("${settings.engine.displayName}: loading ${config.rows} rows into ${scenarios.size} tables")
        try {
            prepare(database, settings.engine.dialect())

            val results = scenarios.map { scenario ->
                log("${settings.engine.displayName}: ${scenario.title}")
                ScenarioResult(scenario.title, measureAll(database, scenario))
            }

            return DatabaseResult("${settings.engine.displayName} ${productVersion(database)}", results)
        } finally {
            if (config.cleanup) drop(database)
        }
    }

    private fun prepare(database: Database, dialect: Dialect) {
        transaction(database) {
            scenarios.forEach { scenario ->
                val table = scenario.table.tableName
                val valueColumn = scenario.table.value.name

                exec("DROP TABLE IF EXISTS $table")
                exec("CREATE TABLE $table (id BIGINT PRIMARY KEY, $valueColumn VARCHAR(40) NOT NULL)")
                dialect.load(table, config.rows, scenario.fill).forEach { exec(it) }
                exec("CREATE INDEX idx_$table ON $table (${scenario.indexColumns})")
                statement(dialect.analyze(table))
            }
        }
    }

    private fun drop(database: Database) {
        transaction(database) {
            scenarios.forEach { exec("DROP TABLE IF EXISTS ${it.table.tableName}") }
        }
    }

    private fun measureAll(database: Database, scenario: Scenario): List<Measurement> =
        scenario.offsets(config.rows, config.pageSize).map { offset ->
            transaction(database) { measure(scenario, offset) }
        }

    private fun measure(scenario: Scenario, offset: Int): Measurement {
        val cursor = cursorBefore(scenario, offset)
        val sort = "${scenario.table.value.name},${scenario.direction.name.lowercase()}"
        val offsetPage = timed(config) { offsetIds(scenario, offset) }
        val normalPage = timed(config) { cursorIds(scenario, normal, cursor, sort) }
        val fastPage = timed(config) { cursorIds(scenario, fast, cursor, sort) }

        check(normalPage.ids == offsetPage.ids && fastPage.ids == offsetPage.ids) {
            "${scenario.title}: the cursor pages at offset $offset are not the rows the OFFSET query returns."
        }

        return Measurement(offset / config.pageSize + 1, offsetPage.ms, normalPage.ms, fastPage.ms)
    }

    private fun offsetIds(scenario: Scenario, offset: Int): List<Long> {
        val table = scenario.table

        return table.selectAll()
            .orderBy(table.value to orderOf(scenario.direction), table.id to SortOrder.ASC)
            .limit(config.pageSize)
            .offset(offset.toLong())
            .map { it[table.id] }
    }

    private fun cursorIds(scenario: Scenario, pagination: Pagination, cursor: String, sort: String): List<Long> {
        val table = scenario.table
        val raw = RawPageRequest(pageSize = config.pageSize.toString(), cursor = cursor, sorts = listOf(sort))
        val request = pagination.normalizeRequest(raw)

        return table.selectAll().paginated(pagination, request).items.map { it[table.id] }
    }

    /** The cursor a client holds after the page that ends just before [offset]. */
    private fun cursorBefore(scenario: Scenario, offset: Int): String {
        val table = scenario.table
        val last = table.selectAll()
            .orderBy(table.value to orderOf(scenario.direction), table.id to SortOrder.ASC)
            .limit(1)
            .offset(offset - 1L)
            .single()
        val anchors = listOf(
            SortCursorAnchor("${table.tableName}.${table.value.name}", scenario.direction, last[table.value]),
            SortCursorAnchor("${table.tableName}.id", SortDirection.ASC, last[table.id].toString())
        )

        return DefaultSortCursorSerializer.serialize(SortCursor(normal.config.cursorVersion, anchors))
    }
}

private fun orderOf(direction: SortDirection): SortOrder = when (direction) {
    SortDirection.ASC -> SortOrder.ASC
    SortDirection.DESC -> SortOrder.DESC
}

/** Runs [block] through the warm-up, then times it, and reports the median with the rows it returned. */
private fun timed(config: BenchmarkConfig, block: () -> List<Long>): Timed {
    var ids = emptyList<Long>()
    repeat(config.warmup) { ids = block() }

    val times = List(config.iterations) {
        val start = System.nanoTime()
        ids = block()
        (System.nanoTime() - start) / NANOS_PER_MILLI
    }

    return Timed(times.sorted()[times.size / 2], ids)
}

/** Runs [sql] as the driver sees it, which also suits a statement that answers with a result set. */
private fun JdbcTransaction.statement(sql: String) {
    (connection.connection as Connection).createStatement().use { it.execute(sql) }
}

/** The version the server reports, without the build date some of them append. */
private fun productVersion(database: Database): String = transaction(database) {
    (connection.connection as Connection).metaData.databaseProductVersion.substringBefore(' ')
}
