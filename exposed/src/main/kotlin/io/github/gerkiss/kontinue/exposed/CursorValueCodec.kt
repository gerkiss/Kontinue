package io.github.gerkiss.kontinue.exposed

/**
 * Turns a sort value into the text that travels inside a cursor, and back.
 *
 * This is deliberately not Exposed's `ColumnType.valueToDB` / `valueFromDB` pair. Those describe how
 * a value is handed to the JDBC driver: they are asymmetric, they read `currentDialect`, and several
 * of them go through binary or driver-specific representations. A cursor is a token handed to a
 * client and read back later, possibly by a different node talking to a different database, so its
 * text has to be stable, dialect independent and timezone independent.
 *
 * Implementations must round-trip: `decode(encode(v))` has to equal `v` for every value the column
 * can hold. [decode] is free to throw on malformed input; the thrown exception is translated into an
 * [io.github.gerkiss.kontinue.core.InvalidCursorException].
 *
 * Every sortable column type Exposed ships with already has a built-in codec. Write one only for a
 * column type the library does not know, which it tells you about when the sort field is declared.
 */
public interface CursorValueCodec<T : Any> {

    /** Renders [value] as cursor text. Never called with null. */
    public fun encode(value: T): String

    /** Parses cursor text produced by [encode]. Throws if [raw] is not valid for this type. */
    public fun decode(raw: String): T
}
