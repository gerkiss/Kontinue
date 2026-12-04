package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.DefaultSortCursorSerializer
import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorAnchor
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.exposed.paginated
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.JdbcTransaction
import org.jetbrains.exposed.v1.jdbc.Query
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.sql.Connection

/** The median time, in milliseconds, of paging to one depth with each of the three approaches. */
internal class Measurement(val page: Int, val offsetMs: Double, val normalMs: Double, val fastMs: Double)

internal class ScenarioResult(val title: String, val measurements: List<Measurement>)

internal class DatabaseResult(val label: String, val scenarios: List<ScenarioResult>)

private class Timed(val ms: Double, val ids: List<Long>)

private const val NANOS_PER_MILLI = 1_000_000.0

/** [JoinedExtrasTable] has no row for every fifth id. */
private const val MISSING_EVERY = 5

/**
 * Pages the benchmark tables three ways, at the same depths: with an OFFSET, and with Kontinue's
 * cursor in its Normal and in its Fast predicate mode. Every approach has to return the rows the
 * OFFSET query does, or the run stops, so a time is only ever reported for the right page.
 */
internal class BenchmarkRunner(private val config: BenchmarkConfig, private val log: (String) -> Unit = ::println) {

    fun run(): List<DatabaseResult> = config.databases.map { run(it) }

    private fun pagination(scenario: Scenario, mode: PredicateMode): Pagination {
        val defaults = PaginationConfig(maxPageSize = config.pageSize, predicateMode = mode)

        return Pagination(defaults.copy(nullSortOrder = scenario.nullSortOrder ?: defaults.nullSortOrder))
    }

    private fun run(settings: DatabaseSettings): DatabaseResult {
        val database = Database.connect(
            url = settings.url,
            user = settings.user.orEmpty(),
            password = settings.password.orEmpty()
        )

        val results = scenarios.map { scenario ->
            log("${settings.engine.displayName}: ${scenario.title}, loading ${config.rows} rows")
            try {
                prepare(database, settings.engine.dialect(), scenario)
                ScenarioResult(scenario.title, measureAll(database, scenario))
            } finally {
                // One table at a time, so an in-memory database never holds more than one.
                if (config.cleanup) drop(database, scenario)
            }
        }

        return DatabaseResult("${settings.engine.displayName} ${productVersion(database)}", results)
    }

    private fun prepare(database: Database, dialect: Dialect, scenario: Scenario) {
        transaction(database) {
            val table = scenario.table.tableName
            val valueColumn = scenario.table.value.name
            val notNull = if (scenario.table.value.columnType.nullable) "" else " NOT NULL"

            exec("DROP TABLE IF EXISTS $table")
            exec("CREATE TABLE $table (id BIGINT PRIMARY KEY, $valueColumn VARCHAR(40)$notNull)")
            dialect.load(table, config.rows, scenario.fill).forEach { exec(it) }
            exec("CREATE INDEX idx_$table ON $table (${scenario.indexColumns(dialect)})")
            statement(dialect.analyze(table))

            if (scenario.leftJoined) {
                val extras = JoinedExtrasTable.tableName

                exec("DROP TABLE IF EXISTS $extras")
                exec("CREATE TABLE $extras (id BIGINT PRIMARY KEY, note VARCHAR(40) NOT NULL)")
                val matched = "${dialect.mod("id", MISSING_EVERY)} <> 0"

                exec("INSERT INTO $extras SELECT id, $valueColumn FROM $table WHERE $matched")
                statement(dialect.analyze(extras))
            }
        }
    }

    private fun drop(database: Database, scenario: Scenario) {
        transaction(database) {
            exec("DROP TABLE IF EXISTS ${scenario.table.tableName}")
            if (scenario.leftJoined) exec("DROP TABLE IF EXISTS ${JoinedExtrasTable.tableName}")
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
        val normalPage = timed(config) { cursorIds(scenario, pagination(scenario, PredicateMode.NORMAL), cursor, sort) }
        val fastPage = timed(config) { cursorIds(scenario, pagination(scenario, PredicateMode.FAST), cursor, sort) }

        check(normalPage.ids == offsetPage.ids && fastPage.ids == offsetPage.ids) {
            "${scenario.title}: the cursor pages at offset $offset are not the rows the OFFSET query returns."
        }

        return Measurement(offset / config.pageSize + 1, offsetPage.ms, normalPage.ms, fastPage.ms)
    }

    private fun offsetIds(scenario: Scenario, offset: Int): List<Long> {
        val table = scenario.table

        return scenario.rows()
            .orderBy(table.value to orderOf(scenario), table.id to idOrderOf(scenario))
            .limit(config.pageSize)
            .offset(offset.toLong())
            .map { it[table.id] }
    }

    private fun cursorIds(scenario: Scenario, pagination: Pagination, cursor: String, sort: String): List<Long> {
        val table = scenario.table
        val raw = RawPageRequest(pageSize = config.pageSize.toString(), cursor = cursor, sorts = listOf(sort))
        val request = pagination.normalizeRequest(raw)

        return scenario.rows().paginated(pagination, request).items.map { it[table.id] }
    }

    /** The cursor a client holds after the page that ends just before [offset]. */
    private fun cursorBefore(scenario: Scenario, offset: Int): String {
        val table = scenario.table
        val last = scenario.rows()
            .orderBy(table.value to orderOf(scenario), table.id to idOrderOf(scenario))
            .limit(1)
            .offset(offset - 1L)
            .single()
        val anchors = listOf(
            SortCursorAnchor("${table.tableName}.${table.value.name}", scenario.direction, last[table.value]),
            SortCursorAnchor("${table.tableName}.id", scenario.direction, last[table.id].toString())
        )
        val joinedAnchors = if (scenario.leftJoined) {
            val extrasId = last.getOrNull(JoinedExtrasTable.id)?.toString()
            listOf(SortCursorAnchor("${JoinedExtrasTable.tableName}.id", scenario.direction, extrasId))
        } else {
            emptyList()
        }

        val cursor = SortCursor(PaginationConfig().cursorVersion, anchors + joinedAnchors)

        return DefaultSortCursorSerializer.serialize(cursor)
    }
}

/** The rows the scenario pages through, LEFT joined to [JoinedExtrasTable] when it says so. */
private fun Scenario.rows(): Query = if (leftJoined) {
    table.join(JoinedExtrasTable, JoinType.LEFT, table.id, JoinedExtrasTable.id).selectAll()
} else {
    table.selectAll()
}

/** The order of the scenario's sort column, with its nulls placed explicitly when it has any. */
private fun orderOf(scenario: Scenario): SortOrder = when (scenario.direction) {
    SortDirection.ASC -> when (scenario.nullSortOrder) {
        null -> SortOrder.ASC
        NullSortOrder.NULLS_FIRST -> SortOrder.ASC_NULLS_FIRST
        NullSortOrder.NULLS_LAST -> SortOrder.ASC_NULLS_LAST
    }
    SortDirection.DESC -> when (scenario.nullSortOrder) {
        null -> SortOrder.DESC
        NullSortOrder.NULLS_FIRST -> SortOrder.DESC_NULLS_FIRST
        NullSortOrder.NULLS_LAST -> SortOrder.DESC_NULLS_LAST
    }
}

/** The order of the id, which follows the scenario's direction as Kontinue's tie-breaker does. */
private fun idOrderOf(scenario: Scenario): SortOrder = when (scenario.direction) {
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
