package io.github.gerkiss.kontinue.core

/**
 * One sort of an ordering: a field, a direction, and — once a cursor has been bound to it — where
 * within that field the previous page stopped.
 *
 * The same type carries a sort through every stage, so [field] shows which stage the sort has reached.
 * Straight out of the [SortParser] it is whatever the client wrote; once [SortFieldScreener] has
 * resolved it against the query's registries it is qualified with the table it resolved to, so
 * "title" becomes "books.title".
 *
 * @param field The field to order by, as written by the client or as qualified by the registry that
 * resolved it
 * @param direction Whether this field runs ascending or descending
 * @param pivotValue The value this field held in the row the previous page ended on, as cursor
 * text. Null on a first page, and null again where that row held no value. [SortPlanBuilder] fills
 * it in from the cursor's matching anchor.
 */
public data class SortSpec(
    val field: String,
    val direction: SortDirection,
    val pivotValue: String? = null
)
