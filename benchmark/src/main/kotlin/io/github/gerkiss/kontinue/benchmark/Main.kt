package io.github.gerkiss.kontinue.benchmark

import java.nio.file.Files
import java.nio.file.Path
import java.util.Properties
import kotlin.io.path.Path
import kotlin.io.path.createDirectories
import kotlin.io.path.exists
import kotlin.io.path.inputStream
import kotlin.io.path.writeText
import kotlin.system.exitProcess

private const val CONFIG_FILE = "benchmark.properties"
private const val LOCAL_CONFIG_FILE = "benchmark.local.properties"

/** The file named on the command line, or the one next to where the benchmark was started from. */
private fun locateConfig(argument: String?): Path {
    val candidates = listOfNotNull(argument?.let { Path(it) }, Path(CONFIG_FILE), Path("benchmark", CONFIG_FILE))

    return candidates.firstOrNull { it.exists() } ?: run {
        System.err.println("No $CONFIG_FILE found. Pass its path as the first argument.")
        exitProcess(1)
    }
}

private fun load(file: Path): Properties = Properties().apply { file.inputStream().use { load(it) } }

fun main(args: Array<String>) {
    val configFile = locateConfig(args.firstOrNull())
    val localFile = configFile.resolveSibling(LOCAL_CONFIG_FILE)
    val sources = listOf(configFile, localFile).filter { it.exists() }.map { load(it) }
    val config = BenchmarkConfig.from(sources)

    if (config.databases.isEmpty()) {
        println("No database is enabled. Set <database>.enabled=true in $configFile.")
        return
    }

    val selected = suites.withCasesTitled(config.cases)
    if (selected.isEmpty()) {
        println("No case title contains \"${config.cases}\". Change cases in $configFile.")
        return
    }

    val results = BenchmarkRunner(config, selected, approaches).run()
    val report = renderMarkdown(config, approaches, results)
    val resultFile = configFile.resolveSibling("build").resolve("benchmark-results.md")

    println()
    println(report)
    Files.createDirectories(resultFile.parent)
    resultFile.writeText(report)
    println()
    println("Written to $resultFile")
}
