package io.github.gerkiss.kontinue.core

/**
 * One term of an ORDER BY clause: the field to order by, its direction, and where its null rows go.
 *
 * [nulls] is set exactly for a nullable field, and the framework integration renders it explicitly,
 * so the dialect's own default never decides where the null rows sit. A field that is not nullable
 * holds no null rows, and its term carries no placement.
 */
public data class OrderTerm(
    val field: SortField<*>,
    val direction: SortDirection,
    val nulls: NullSortOrder?
)
