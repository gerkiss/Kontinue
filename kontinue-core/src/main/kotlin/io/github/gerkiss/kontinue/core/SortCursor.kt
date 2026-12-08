package io.github.gerkiss.kontinue.core

/**
 * The ordering a page ended on, as anchors the next page continues from.
 *
 * [version] identifies the shape of the cursor this instance was built with. It is stamped from
 * [PaginationConfig.cursorVersion] when the cursor is built, and checked against that same setting
 * when a token comes back in: a cursor carrying any other version is rejected as invalid. Raising
 * `cursorVersion` is therefore how a deployment retires the tokens it handed out before a change
 * that made them unreadable, such as a different anchor set or value encoding.
 *
 * @param version The cursor version this one was issued with
 * @param anchors One anchor per sort of the page's ordering, in that same order
 */
public data class SortCursor(
    val version: Int,
    val anchors: List<SortCursorAnchor>
)

/**
 * Where one sort of the ordering stood in the row a page ended on.
 *
 * The anchors are what make a cursor belong to one ordering and no other. A request whose sorts do
 * not match them field for field and direction for direction is rejected, rather than paged from a
 * boundary that was drawn in a different order.
 *
 * @param field The field this anchors, named as the plan named it
 * @param direction The direction that field ran in when the cursor was issued
 * @param value The field's value in that row as cursor text, or null where the row held none
 */
public data class SortCursorAnchor(
    val field: String,
    val direction: SortDirection,
    val value: String?
)
