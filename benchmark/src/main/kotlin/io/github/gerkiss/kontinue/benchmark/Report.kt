package io.github.gerkiss.kontinue.benchmark

import java.util.Locale

private fun milliseconds(value: Double): String =
    String.format(Locale.ROOT, if (value < 1) "%.2f" else "%.1f", value)

/** The results as markdown, one table per database and scenario, ready to paste into a document. */
internal fun renderMarkdown(config: BenchmarkConfig, results: List<DatabaseResult>): String = buildString {
    appendLine(
        "Median milliseconds of ${config.iterations} calls after ${config.warmup} warm-up calls, " +
            "${config.rows} rows per table, ${config.pageSize} rows per page."
    )

    results.forEach { database ->
        appendLine()
        appendLine("### ${database.label}")

        database.scenarios.forEach { scenario ->
            appendLine()
            appendLine("**${scenario.title}**")
            appendLine()
            appendLine("| Page | OFFSET | Normal mode | Fast mode |")
            appendLine("| ---: | ---: | ---: | ---: |")
            scenario.measurements.forEach {
                val cells =
                    listOf(
                        it.page.toString(),
                        milliseconds(it.offsetMs),
                        milliseconds(it.normalMs),
                        milliseconds(it.fastMs)
                    )
                appendLine(cells.joinToString(prefix = "| ", separator = " | ", postfix = " |"))
            }
        }
    }
}
