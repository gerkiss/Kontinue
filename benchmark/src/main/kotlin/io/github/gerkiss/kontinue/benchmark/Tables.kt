package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Table

/** A table of [rows] ids and one text column, which is the column its pages are sorted by. */
internal abstract class BenchmarkTable(name: String, valueName: String) : Table(name), SortableTable {
    val id = long("id")
    val value = varchar(valueName, VALUE_LENGTH)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(value)
    }

    private companion object {
        const val VALUE_LENGTH = 40
    }
}

/** Read in ascending order, from an index on `(title, id)`. */
internal object AscendingTable : BenchmarkTable("kontinue_bench_asc", "title")

/** Read in descending order, from an index on `(title DESC, id)`. */
internal object DescendingTable : BenchmarkTable("kontinue_bench_desc", "title")

/** Read in ascending order on a column with only three values. */
internal object StatusTable : BenchmarkTable("kontinue_bench_status", "status")
