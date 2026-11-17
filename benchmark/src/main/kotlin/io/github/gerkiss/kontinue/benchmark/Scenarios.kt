package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.SortDirection

/**
 * One way of paging a benchmark [table], and the pages to time it at.
 *
 * @param indexColumns The index the database is given, matching the order the pages are read in
 * @param offsets Where the timed pages start, as the number of rows before them
 */
internal class Scenario(
    val title: String,
    val table: BenchmarkTable,
    val direction: SortDirection,
    val fill: Fill,
    val indexColumns: String,
    val offsets: (rows: Int, pageSize: Int) -> List<Int>
)

private const val SHALLOW_PERCENT = 2
private const val MIDDLE_PERCENT = 20
private const val INSIDE_THE_MIDDLE_GROUP_PERCENT = 60

private const val PERCENT = 100

private fun share(total: Int, percent: Int): Int = total / PERCENT * percent

/** A shallow, a middle and the deepest page of the table. */
private fun depths(rows: Int, pageSize: Int): List<Int> {
    val pages = rows / pageSize
    val pageNumbers = listOf(share(pages, SHALLOW_PERCENT), share(pages, MIDDLE_PERCENT), pages - 1)

    return pageNumbers.map { maxOf(it, 1) * pageSize }.distinct()
}

/** The rows at 2%, 20% and 60% of the table, which for three groups lands inside the middle one. */
private fun insideTheMiddleGroup(rows: Int, pageSize: Int): List<Int> {
    val offsets = listOf(
        share(rows, SHALLOW_PERCENT),
        share(rows, MIDDLE_PERCENT),
        share(rows, INSIDE_THE_MIDDLE_GROUP_PERCENT)
    )

    return offsets.map { maxOf(it, pageSize) }.distinct()
}

internal val scenarios = listOf(
    Scenario("Ascending by a title", AscendingTable, SortDirection.ASC, Fill.TITLE, "title, id", ::depths),
    Scenario("Descending by a title", DescendingTable, SortDirection.DESC, Fill.TITLE, "title DESC, id", ::depths),
    Scenario(
        "Ascending by a column with three values",
        StatusTable,
        SortDirection.ASC,
        Fill.STATUS,
        "status, id",
        ::insideTheMiddleGroup
    )
)
