package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.Query

/** One column of an order, and its direction. */
internal class OrderKey(val column: Column<*>, val direction: SortDirection)

internal fun asc(column: Column<*>): OrderKey = OrderKey(column, SortDirection.ASC)

internal fun desc(column: Column<*>): OrderKey = OrderKey(column, SortDirection.DESC)

private const val PERCENT = 100

/**
 * Where a case's timed pages start, each given as a share of the table's pages in percent. A share
 * is rounded down to a whole page, and stays between the second page and the last one, so 100 is
 * the deepest page.
 */
internal class Depths(private val percents: List<Int>) {

    /** Returns the offsets the timed pages start at, in a table of [rows] rows read [pageSize] at a time. */
    fun offsets(rows: Int, pageSize: Int): List<Int> {
        val pages = rows / pageSize

        return percents.map { (pages / PERCENT * it).coerceIn(1, pages - 1) * pageSize }.distinct()
    }
}

internal fun pages(vararg percents: Int): Depths = Depths(percents.toList())

/**
 * One way of paging through a query, and the pages to time it at.
 *
 * Every other part of the measurement comes from this declaration: the sort the client asks for, the
 * ORDER BY of the OFFSET query, the index the database is given, and how a returned row is told
 * apart from the others.
 *
 * @param query Returns a new query over the rows to page through
 * @param sort The order the client asks for
 * @param tieBreaker The keys Kontinue appends to [sort] to make the order unique, written out by
 * hand. The OFFSET query orders by them as well, so a cursor page only matches it when Kontinue
 * appends exactly these.
 * @param nullSortOrder Where the null rows go; required when a key's column is nullable
 * @param index The columns of the index the database is given, by default the whole order as written
 * @param depths The pages to time
 */
internal class Case(
    val title: String,
    val query: () -> Query,
    val sort: List<OrderKey>,
    val tieBreaker: List<OrderKey>,
    val nullSortOrder: NullSortOrder? = null,
    val index: List<OrderKey> = sort + tieBreaker,
    val depths: Depths
) {
    /** The whole order: [sort], then [tieBreaker]. */
    val order: List<OrderKey> = sort + tieBreaker

    init {
        val nullable =
            order
                .map { it.column }
                .filter { it.columnType.nullable }
                .map { "${it.table.tableName}.${it.name}" }
        require(nullSortOrder != null || nullable.isEmpty()) {
            "$title: ${nullable.joinToString()} is nullable, so it needs a nullSortOrder."
        }

        val indexedTables = index.map { it.column.table }.distinct()
        require(indexedTables.size == 1) {
            "$title: every column of the index must come from one table, not " +
                "${indexedTables.joinToString { it.tableName }}."
        }
    }

    /** The table the index is built on. */
    private val indexedTable: Table = index.first().column.table

    /** The name of the index built for this case. */
    private val indexName: String = "idx_${indexedTable.tableName}"

    /** The sorts the client sends, as a request spells them. */
    val requestSorts: List<String> = sort.map { "${it.column.name},${it.direction.name.lowercase()}" }

    /**
     * Returns a new [query] ordered by [order] as written out here: the order of the OFFSET query, and
     * so the one the cursor pages have to follow.
     */
    fun queryInOrder(): Query = order.fold(query()) { ordered, key -> ordered.orderBy(key.column, sortOrderOf(key)) }

    /** Returns the values of the tie-breaker in [row], which tell it apart from every other row. */
    fun identityOf(row: ResultRow): List<Any?> = tieBreaker.map { row[it.column] }

    /**
     * Returns the statement that creates the index [indexName] on [index], on [dialect]: each column in
     * its direction, a nullable one with its nulls where [nullSortOrder] places them, as far as the
     * database can declare it.
     */
    fun createIndex(dialect: Dialect): String {
        val columns = index.joinToString { key ->
            val direction = if (key.direction == SortDirection.DESC) " DESC" else ""
            val nulls = nullSortOrder.takeIf { key.column.columnType.nullable }?.let(dialect::indexNullOrdering)

            "${key.column.name}$direction${nulls.orEmpty()}"
        }

        return "CREATE INDEX $indexName ON ${indexedTable.tableName} ($columns)"
    }

    private fun sortOrderOf(key: OrderKey): SortOrder {
        val nulls = nullSortOrder.takeIf { key.column.columnType.nullable }

        return when (key.direction) {
            SortDirection.ASC -> when (nulls) {
                null -> SortOrder.ASC
                NullSortOrder.NULLS_FIRST -> SortOrder.ASC_NULLS_FIRST
                NullSortOrder.NULLS_LAST -> SortOrder.ASC_NULLS_LAST
            }
            SortDirection.DESC -> when (nulls) {
                null -> SortOrder.DESC
                NullSortOrder.NULLS_FIRST -> SortOrder.DESC_NULLS_FIRST
                NullSortOrder.NULLS_LAST -> SortOrder.DESC_NULLS_LAST
            }
        }
    }
}

/** The tables a group of cases reads, and those cases. Each case gets the tables freshly loaded. */
internal class Suite(val tables: List<BenchmarkTable>, val cases: List<Case>)

/**
 * Returns these suites with only the cases whose title contains [text], case ignored, and without the
 * suites left with none; all of them when [text] is null.
 */
internal fun List<Suite>.withCasesTitled(text: String?): List<Suite> {
    if (text == null) return this

    return map { suite -> Suite(suite.tables, suite.cases.filter { it.title.contains(text, ignoreCase = true) }) }
        .filter { it.cases.isNotEmpty() }
}
