package io.github.gerkiss.kontinue.benchmark

/**
 * What a benchmark column holds: an SQL expression over the row number `x`, which runs from 1 to the
 * number of rows. It is built from [Dialect]'s expressions, so one fill serves every database.
 */
internal fun interface Fill {

    /** Returns the expression that fills row `x` of a table of [rows] rows on [dialect]. */
    fun expression(dialect: Dialect, rows: Int): String
}

private const val TITLE_REPEATS = 2
private const val TITLE_DIGITS = 7

/** Returns titles held by two rows each, so the order has ties but almost every value is its own: `title_0000001`. */
internal fun pairedTitles(): Fill = Fill { dialect, _ ->
    dialect.concat("'title_'", dialect.zeroPadded(dialect.quotient("x", TITLE_REPEATS), TITLE_DIGITS))
}

/**
 * Returns one of [count] letters from `A` up, each held by one run of consecutive rows of equal
 * length, so the order has huge ties and a group starts every `1 / count` of the table.
 */
internal fun groups(count: Int): Fill = Fill { _, rows ->
    val size = rows / count
    val branches = (1 until count).joinToString(" ") { "WHEN x <= ${size * it} THEN '${'A' + it - 1}'" }

    "CASE $branches ELSE '${'A' + count - 1}' END"
}

/** Returns one of [count] values, [prefix] followed by 1 up to [count], taken by the rows in turn. */
internal fun cycling(prefix: String, count: Int): Fill = Fill { dialect, _ ->
    dialect.concat("'$prefix'", "(${dialect.mod("x", count)} + 1)")
}

/** Returns what [fill] holds, except null in every [every]th row. */
internal fun nullEvery(every: Int, fill: Fill): Fill = Fill { dialect, rows ->
    "CASE WHEN ${dialect.mod("x", every)} = 0 THEN NULL ELSE ${fill.expression(dialect, rows)} END"
}
