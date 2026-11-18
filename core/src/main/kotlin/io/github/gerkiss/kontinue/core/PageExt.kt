package io.github.gerkiss.kontinue.core

/**
 * Returns the same page with [mapper] applied to every row.
 *
 * The cursor and the metadata are carried over untouched: they describe the query the rows came
 * from, which mapping the rows does not change.
 */
public fun <T, K> Page<T>.map(mapper: (T) -> K): Page<K> = Page(
    items = items.map(mapper),
    nextCursor = nextCursor,
    metadata = metadata
)
