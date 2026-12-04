package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection

/**
 * One way of paging a benchmark [table], and the pages to time it at.
 *
 * @param nullSortOrder Where the null rows go, for a [table] whose sort column is nullable; null for
 * one whose column holds a value in every row
 * @param indexColumns The index the database is given, matching the order the pages are read in as
 * closely as the database can declare it
 * @param offsets Where the timed pages start, as the number of rows before them
 * @param leftJoined Whether [table] is LEFT joined to [JoinedExtrasTable] by its id
 */
internal class Scenario(
    val title: String,
    val table: BenchmarkTable,
    val direction: SortDirection,
    val fill: Fill,
    val indexColumns: (Dialect) -> String,
    val offsets: (rows: Int, pageSize: Int) -> List<Int>,
    val nullSortOrder: NullSortOrder? = null,
    val leftJoined: Boolean = false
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

private const val INSIDE_THE_FIRST_GRADE_PERCENT = 30
private const val INSIDE_THE_THIRD_GRADE_PERCENT = 70

/**
 * The rows at 2%, 30% and 70% of the table. With a fifth of the rows null and placed first
 * ([Fill.NULLABLE_GRADE]), the first is among the nulls and the others inside the groups of the
 * first and the third grade.
 */
private fun insideTheGrades(rows: Int, pageSize: Int): List<Int> {
    val offsets = listOf(
        share(rows, SHALLOW_PERCENT),
        share(rows, INSIDE_THE_FIRST_GRADE_PERCENT),
        share(rows, INSIDE_THE_THIRD_GRADE_PERCENT)
    )

    return offsets.map { maxOf(it, pageSize) }.distinct()
}

private const val BEFORE_THE_NULLS_FIRST_BOUNDARY_PERCENT = 19
private const val HALF_PERCENT = 50
private const val BEFORE_THE_NULLS_LAST_BOUNDARY_PERCENT = 79
private const val AFTER_THE_NULLS_LAST_BOUNDARY_PERCENT = 81

/**
 * Pages on both sides of the boundary between the null rows and the others, and the deepest page.
 * A fifth of the rows is null ([Fill.NULLABLE_TITLE]), so with the nulls first the pages at 2% and
 * 19% are inside them, and with the nulls last the pages at 81% and the last one are. The pages at
 * 79% and 81% are the deepest ones just before and after the boundary of nulls placed last.
 */
private fun acrossTheNullBoundary(rows: Int, pageSize: Int): List<Int> {
    val pages = rows / pageSize
    val pageNumbers = listOf(
        share(pages, SHALLOW_PERCENT),
        share(pages, BEFORE_THE_NULLS_FIRST_BOUNDARY_PERCENT),
        share(pages, HALF_PERCENT),
        share(pages, BEFORE_THE_NULLS_LAST_BOUNDARY_PERCENT),
        share(pages, AFTER_THE_NULLS_LAST_BOUNDARY_PERCENT),
        pages - 1
    )

    return pageNumbers.map { maxOf(it, 1) * pageSize }.distinct()
}

private fun nullableScenario(
    table: NullableTextTable,
    direction: SortDirection,
    nullSortOrder: NullSortOrder
): Scenario {
    val directionName = direction.name.lowercase()
    val nullsName = when (nullSortOrder) {
        NullSortOrder.NULLS_FIRST -> "nulls first"
        NullSortOrder.NULLS_LAST -> "nulls last"
    }

    return Scenario(
        title = "${directionName.replaceFirstChar { it.uppercase() }}ending by a nullable title, $nullsName",
        table = table,
        direction = direction,
        fill = Fill.NULLABLE_TITLE,
        indexColumns = { dialect ->
            "title ${direction.name}${dialect.indexNullOrdering(nullSortOrder)}, id ${direction.name}"
        },
        offsets = ::acrossTheNullBoundary,
        nullSortOrder = nullSortOrder
    )
}

internal val scenarios = listOf(
    Scenario("Ascending by a title", AscendingTable, SortDirection.ASC, Fill.TITLE, { "title, id" }, ::depths),
    Scenario(
        title = "Ascending by a title, LEFT joined to a table missing every fifth row",
        table = JoinedAscendingTable,
        direction = SortDirection.ASC,
        fill = Fill.TITLE,
        indexColumns = { "title, id" },
        offsets = ::depths,
        leftJoined = true
    ),
    Scenario(
        "Descending by a title",
        DescendingTable,
        SortDirection.DESC,
        Fill.TITLE,
        { "title, id" },
        ::depths
    ),
    Scenario(
        "Ascending by a column with three values",
        StatusTable,
        SortDirection.ASC,
        Fill.STATUS,
        { "status, id" },
        ::insideTheMiddleGroup
    ),
    Scenario(
        "Descending by a column with three values",
        StatusDescendingTable,
        SortDirection.DESC,
        Fill.STATUS,
        { "status, id" },
        ::insideTheMiddleGroup
    ),
    nullableScenario(NullableAscNullsLastTable, SortDirection.ASC, NullSortOrder.NULLS_LAST),
    nullableScenario(NullableAscNullsFirstTable, SortDirection.ASC, NullSortOrder.NULLS_FIRST),
    nullableScenario(NullableDescNullsLastTable, SortDirection.DESC, NullSortOrder.NULLS_LAST),
    nullableScenario(NullableDescNullsFirstTable, SortDirection.DESC, NullSortOrder.NULLS_FIRST),
    Scenario(
        title = "Ascending by a nullable column with four values, nulls first",
        table = NullableGradeNullsFirstTable,
        direction = SortDirection.ASC,
        fill = Fill.NULLABLE_GRADE,
        indexColumns = { dialect -> "grade${dialect.indexNullOrdering(NullSortOrder.NULLS_FIRST)}, id" },
        offsets = ::insideTheGrades,
        nullSortOrder = NullSortOrder.NULLS_FIRST
    )
)
