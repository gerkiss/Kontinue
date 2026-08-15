package io.github.gerkiss.kontinue.core

public fun <T, K> Page<T>.map(mapper: (T) -> K): Page<K> = Page(
    items = items.map(mapper),
    nextCursor = nextCursor,
    metadata = metadata
)