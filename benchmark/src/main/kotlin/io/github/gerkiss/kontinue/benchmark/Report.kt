package io.github.gerkiss.kontinue.benchmark

import java.util.Locale

private fun milliseconds(value: Double): String =
    String.format(Locale.ROOT, if (value < 1) "%.2f" else "%.1f", value)

private fun page(value: Int): String = String.format(Locale.ROOT, "%,d", value)

private fun row(cells: List<String>): String = cells.joinToString(prefix = "| ", separator = " | ", postfix = " |")

/**
 * Returns the results as markdown in the shape of `docs/BENCHMARK.md`: a section per database, a
 * table per case, a column per one of [approaches], each time followed by the plan it ran with.
 */
internal fun renderMarkdown(
    config: BenchmarkConfig,
    approaches: List<Approach>,
    results: List<DatabaseResult>
): String =
    buildString {
        appendLine(
            "Median milliseconds of ${config.iterations} calls after ${config.warmup} warm-up calls, " +
                "${config.rows} rows per table, ${config.pageSize} rows per page. Next to each time, how the " +
                "database read the page:"
        )
        appendLine()
        Plan.entries.forEach { appendLine("- `${it.label}`: ${it.meaning}.") }

        results.forEach { database ->
            appendLine()
            appendLine("## ${database.label}")

            database.cases.forEach { case ->
                appendLine()
                appendLine("### ${case.title}")
                appendLine()
                appendLine(row(listOf("Page") + approaches.map { it.label }))
                appendLine(row(List(approaches.size + 1) { "---:" }))
                case.measurements.forEach { measurement ->
                    val cells = measurement.readings.map { "${milliseconds(it.millis)} ${it.plan.label}" }
                    appendLine(row(listOf(page(measurement.page)) + cells))
                }
            }
        }
    }
