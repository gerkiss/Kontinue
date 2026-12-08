package io.github.gerkiss.kontinue.benchmark

import java.util.Locale

private fun milliseconds(value: Double): String =
    String.format(Locale.ROOT, if (value < 1) "%.2f" else "%.1f", value)

private fun page(value: Int): String = String.format(Locale.ROOT, "%,d", value)

private fun row(cells: List<String>): String = cells.joinToString(prefix = "| ", separator = " | ", postfix = " |")

/**
 * Returns the results as markdown in the shape of `docs/BENCHMARK.md`: a section per database, a
 * table per case, a column per one of [approaches].
 */
internal fun renderMarkdown(
    config: BenchmarkConfig,
    approaches: List<Approach>,
    results: List<DatabaseResult>
): String =
    buildString {
        appendLine(
            "Median milliseconds of ${config.iterations} calls after ${config.warmup} warm-up calls, " +
                "${config.rows} rows per table, ${config.pageSize} rows per page."
        )

        results.forEach { database ->
            appendLine()
            appendLine("## ${database.label}")

            database.cases.forEach { case ->
                appendLine()
                appendLine("### ${case.title}")
                appendLine()
                appendLine(row(listOf("Page") + approaches.map { it.label }))
                appendLine(row(List(approaches.size + 1) { "---:" }))
                case.measurements.forEach { appendLine(row(listOf(page(it.page)) + it.millis.map(::milliseconds))) }
            }
        }
    }
