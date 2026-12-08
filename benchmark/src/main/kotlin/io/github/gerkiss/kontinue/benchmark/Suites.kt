// The numbers here are the catalogue itself: group sizes, and the shares of the table the pages are timed at.
@file:Suppress("MagicNumber")

package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.jdbc.selectAll

private val titles = TextTable("kontinue_bench_title", "title", pairedTitles())

private val titleNotes = SparseNoteTable("kontinue_bench_title_note", main = titles, missingEvery = 5)

private val statuses = TextTable("kontinue_bench_status", "status", groups(3))

private val nullableTitles = NullableTextTable("kontinue_bench_nullable_title", "title", nullEvery(5, pairedTitles()))

private val grades = NullableTextTable("kontinue_bench_grade", "grade", nullEvery(5, cycling("grade_", 4)))

/** A shallow, a middle and the deepest page. */
private val shallowMiddleDeepest = pages(2, 20, 100)

/**
 * Pages on both sides of the boundary between the null rows, a fifth of the table, and the others.
 * With the nulls first the pages at 2% and 19% are among them, with the nulls last the pages at 81%
 * and the last one are; 79% and 81% are the deepest pages just before and after that boundary.
 */
private val acrossTheNullBoundary = pages(2, 19, 50, 79, 81, 100)

/** Every case, grouped by the tables it reads, in the order they run and are reported. */
internal val suites = listOf(
    Suite(
        tables = listOf(titles, titleNotes),
        cases = listOf(
            Case(
                title = "Ascending by a title",
                query = { titles.selectAll() },
                sort = listOf(asc(titles.value)),
                tieBreaker = listOf(asc(titles.id)),
                depths = shallowMiddleDeepest
            ),
            Case(
                title = "Ascending by a title, LEFT joined to a table missing every fifth row",
                query = { titles.join(titleNotes, JoinType.LEFT, titles.id, titleNotes.id).selectAll() },
                sort = listOf(asc(titles.value)),
                tieBreaker = listOf(asc(titles.id)),
                depths = shallowMiddleDeepest
            ),
            Case(
                title = "Descending by a title",
                query = { titles.selectAll() },
                sort = listOf(desc(titles.value)),
                tieBreaker = listOf(desc(titles.id)),
                // A plain index, read backwards.
                index = listOf(asc(titles.value), asc(titles.id)),
                depths = shallowMiddleDeepest
            )
        )
    ),
    Suite(
        tables = listOf(statuses),
        cases = listOf(
            Case(
                title = "Ascending by a column with three values",
                query = { statuses.selectAll() },
                sort = listOf(asc(statuses.value)),
                tieBreaker = listOf(asc(statuses.id)),
                // 60% lands inside the middle group.
                depths = pages(2, 20, 60)
            ),
            Case(
                title = "Descending by a column with three values",
                query = { statuses.selectAll() },
                sort = listOf(desc(statuses.value)),
                tieBreaker = listOf(desc(statuses.id)),
                // A plain index, read backwards.
                index = listOf(asc(statuses.value), asc(statuses.id)),
                // 60% lands inside the middle group.
                depths = pages(2, 20, 60)
            )
        )
    ),
    Suite(
        tables = listOf(nullableTitles),
        cases = listOf(
            Case(
                title = "Ascending by a nullable title, nulls last",
                query = { nullableTitles.selectAll() },
                sort = listOf(asc(nullableTitles.value)),
                tieBreaker = listOf(asc(nullableTitles.id)),
                nullSortOrder = NullSortOrder.NULLS_LAST,
                depths = acrossTheNullBoundary
            ),
            Case(
                title = "Ascending by a nullable title, nulls first",
                query = { nullableTitles.selectAll() },
                sort = listOf(asc(nullableTitles.value)),
                tieBreaker = listOf(asc(nullableTitles.id)),
                nullSortOrder = NullSortOrder.NULLS_FIRST,
                depths = acrossTheNullBoundary
            ),
            Case(
                title = "Descending by a nullable title, nulls last",
                query = { nullableTitles.selectAll() },
                sort = listOf(desc(nullableTitles.value)),
                tieBreaker = listOf(desc(nullableTitles.id)),
                nullSortOrder = NullSortOrder.NULLS_LAST,
                depths = acrossTheNullBoundary
            ),
            Case(
                title = "Descending by a nullable title, nulls first",
                query = { nullableTitles.selectAll() },
                sort = listOf(desc(nullableTitles.value)),
                tieBreaker = listOf(desc(nullableTitles.id)),
                nullSortOrder = NullSortOrder.NULLS_FIRST,
                depths = acrossTheNullBoundary
            )
        )
    ),
    Suite(
        tables = listOf(grades),
        cases = listOf(
            Case(
                title = "Ascending by a nullable column with four values, nulls first",
                query = { grades.selectAll() },
                sort = listOf(asc(grades.value)),
                tieBreaker = listOf(asc(grades.id)),
                nullSortOrder = NullSortOrder.NULLS_FIRST,
                // 2% is among the nulls, 30% and 70% inside the groups of the first and the third grade.
                depths = pages(2, 30, 70)
            )
        )
    )
)
