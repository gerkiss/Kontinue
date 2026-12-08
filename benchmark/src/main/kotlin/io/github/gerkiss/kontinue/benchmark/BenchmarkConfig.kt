package io.github.gerkiss.kontinue.benchmark

import java.util.Properties

/** The databases the benchmark knows how to set up. [key] prefixes that database's settings. */
internal enum class Engine(val key: String, val displayName: String) {
    H2("h2", "H2"),
    POSTGRESQL("postgresql", "PostgreSQL"),
    MYSQL("mysql", "MySQL"),
    SQLITE("sqlite", "SQLite")
}

/** Where to connect to run the benchmark on one [engine]. */
internal data class DatabaseSettings(
    val engine: Engine,
    val url: String,
    val user: String?,
    val password: String?
)

/**
 * What to run, and on which of the databases that are enabled.
 *
 * @param cases Text the title of a case has to contain, case ignored, for the case to run; null runs
 * every case
 */
internal data class BenchmarkConfig(
    val rows: Int,
    val pageSize: Int,
    val warmup: Int,
    val iterations: Int,
    val cleanup: Boolean,
    val cases: String?,
    val databases: List<DatabaseSettings>
) {
    companion object {
        private const val DEFAULT_ROWS = 1_000_000
        private const val DEFAULT_PAGE_SIZE = 20
        private const val DEFAULT_WARMUP = 5
        private const val DEFAULT_ITERATIONS = 15

        /** The smallest table, in pages, that still has a page deep enough to need a cursor. */
        private const val MIN_PAGES = 10

        fun from(vararg sources: Properties): BenchmarkConfig = from(sources.toList())

        /** Reads the settings from [sources]; where two of them set the same key, the later one wins. */
        fun from(sources: List<Properties>): BenchmarkConfig {
            val settings = Properties()
            sources.forEach { settings.putAll(it) }

            val rows = settings.int("rows", DEFAULT_ROWS, atLeast = 1)
            val pageSize = settings.int("pageSize", DEFAULT_PAGE_SIZE, atLeast = 1)
            require(rows >= pageSize * MIN_PAGES) {
                "rows must be at least $MIN_PAGES pages of pageSize, got: rows=$rows and pageSize=$pageSize."
            }

            return BenchmarkConfig(
                rows = rows,
                pageSize = pageSize,
                warmup = settings.int("warmup", DEFAULT_WARMUP, atLeast = 0),
                iterations = settings.int("iterations", DEFAULT_ITERATIONS, atLeast = 1),
                cleanup = settings.boolean("cleanup", default = true),
                cases = settings.getProperty("cases")?.trim()?.takeIf { it.isNotEmpty() },
                databases = Engine.entries.mapNotNull { settings.databaseFor(it) }
            )
        }

        private fun Properties.int(key: String, default: Int, atLeast: Int): Int {
            val raw = getProperty(key)?.trim()?.takeIf { it.isNotEmpty() } ?: return default
            val value = raw.toIntOrNull()
            require(value != null && value >= atLeast) { "$key must be an integer of at least $atLeast, got: $raw." }

            return value
        }

        private fun Properties.boolean(key: String, default: Boolean): Boolean {
            val raw = getProperty(key)?.trim()?.lowercase()?.takeIf { it.isNotEmpty() } ?: return default
            require(raw == "true" || raw == "false") { "$key must be true or false, got: $raw." }

            return raw.toBoolean()
        }

        private fun Properties.databaseFor(engine: Engine): DatabaseSettings? {
            if (!boolean("${engine.key}.enabled", default = false)) return null

            val url = getProperty("${engine.key}.url")?.trim().orEmpty()
            require(url.isNotEmpty()) { "${engine.key}.url is required when ${engine.key}.enabled is true." }

            return DatabaseSettings(
                engine = engine,
                url = url,
                user = getProperty("${engine.key}.user")?.trim()?.takeIf { it.isNotEmpty() },
                password = getProperty("${engine.key}.password")?.takeIf { it.isNotEmpty() }
            )
        }
    }
}
