package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table

private const val VALUE_LENGTH = 40

/** A table the benchmark creates through Exposed and fills itself. */
internal abstract class BenchmarkTable(name: String) : Table(name), SortableTable {

    /** Returns the statements that fill this table, on [dialect], with [rows] rows' worth of data. */
    abstract fun load(dialect: Dialect, rows: Int): List<String>
}

/** A table of ids 1 to the number of rows and one text column, [value], filled as [fill] says. */
internal sealed class ValueTable(name: String, private val fill: Fill) : BenchmarkTable(name) {
    val id = long("id")

    /** The column the cases sort by. */
    abstract val value: Column<out String?>

    override val primaryKey = PrimaryKey(id)

    override fun load(dialect: Dialect, rows: Int): List<String> = dialect.insertSeries(
        table = tableName,
        columns = listOf(id.name, value.name),
        values = listOf("x", fill.expression(dialect, rows)),
        rows = rows
    )
}

/** A [ValueTable] whose column holds a value in every row. */
internal class TextTable(name: String, valueName: String, fill: Fill) : ValueTable(name, fill) {
    override val value = varchar(valueName, VALUE_LENGTH)

    override val registry = sortFieldRegistry {
        field(value)
    }
}

/** A [ValueTable] whose column is nullable. */
internal class NullableTextTable(name: String, valueName: String, fill: Fill) : ValueTable(name, fill) {
    override val value = varchar(valueName, VALUE_LENGTH).nullable()

    override val registry = sortFieldRegistry {
        field(value)
    }
}

/**
 * A row for each id of [main] except every [missingEvery]th, holding that row's value as its
 * [note], so a LEFT join from [main] leaves those rows with nulls on this side.
 */
internal class SparseNoteTable(name: String, private val main: TextTable, private val missingEvery: Int) :
    BenchmarkTable(name) {
    val id = long("id")
    val note = varchar("note", VALUE_LENGTH)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(note)
    }

    override fun load(dialect: Dialect, rows: Int): List<String> = listOf(
        "INSERT INTO $tableName (${id.name}, ${note.name}) " +
            "SELECT ${main.id.name}, ${main.value.name} FROM ${main.tableName} " +
            "WHERE ${dialect.mod(main.id.name, missingEvery)} <> 0"
    )
}
