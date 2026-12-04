package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table

private const val VALUE_LENGTH = 40

/** A table of [rows] ids and one text column, which is the column its pages are sorted by. */
internal sealed class BenchmarkTable(name: String) : Table(name), SortableTable {
    val id = long("id")

    /** The column the pages are sorted by. */
    abstract val value: Column<out String?>

    override val primaryKey = PrimaryKey(id)
}

/** A benchmark table whose sort column holds a value in every row. */
internal sealed class TextTable(name: String, valueName: String) : BenchmarkTable(name) {
    override val value = varchar(valueName, VALUE_LENGTH)

    override val registry = sortFieldRegistry {
        field(value)
    }
}

/** A benchmark table whose sort column is nullable. */
internal sealed class NullableTextTable(name: String, valueName: String) : BenchmarkTable(name) {
    override val value = varchar(valueName, VALUE_LENGTH).nullable()

    override val registry = sortFieldRegistry {
        field(value)
    }
}

/** Read in ascending order, from an index on `(title, id)`. */
internal object AscendingTable : TextTable("kontinue_bench_asc", "title")

/** Read in ascending order, from an index on `(title, id)`, LEFT joined to [JoinedExtrasTable]. */
internal object JoinedAscendingTable : TextTable("kontinue_bench_join_asc", "title")

/**
 * A row for four ids in five of [JoinedAscendingTable], so a LEFT join to it leaves every fifth row
 * with nulls on this side.
 */
internal object JoinedExtrasTable : Table("kontinue_bench_join_extra"), SortableTable {
    val id = long("id")
    val note = varchar("note", VALUE_LENGTH)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(note)
    }
}

/** Read in descending order, from an index on `(title, id)` read backwards. */
internal object DescendingTable : TextTable("kontinue_bench_desc", "title")

/** Read in ascending order on a column with only three values. */
internal object StatusTable : TextTable("kontinue_bench_status", "status")

/** Read in descending order on a column with only three values. */
internal object StatusDescendingTable : TextTable("kontinue_bench_status_desc", "status")

/** Read in ascending order on a nullable column, nulls last. */
internal object NullableAscNullsLastTable : NullableTextTable("kontinue_bench_null_asc_last", "title")

/** Read in ascending order on a nullable column, nulls first. */
internal object NullableAscNullsFirstTable : NullableTextTable("kontinue_bench_null_asc_first", "title")

/** Read in descending order on a nullable column, nulls last. */
internal object NullableDescNullsLastTable : NullableTextTable("kontinue_bench_null_desc_last", "title")

/** Read in descending order on a nullable column, nulls first. */
internal object NullableDescNullsFirstTable : NullableTextTable("kontinue_bench_null_desc_first", "title")

/** Read in ascending order on a nullable column with only four values, nulls first. */
internal object NullableGradeNullsFirstTable : NullableTextTable("kontinue_bench_null_grade_first", "grade")
