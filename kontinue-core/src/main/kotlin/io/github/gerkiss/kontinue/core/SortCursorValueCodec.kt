package io.github.gerkiss.kontinue.core

/**
 * Turns one sort field's values into the text that travels inside a cursor, and back.
 *
 * A cursor is a token handed to a client and read back later, possibly by a different node talking
 * to a different database, so the text has to be stable, dialect independent and timezone
 * independent. That rules out the form a database driver is handed, which may depend on the dialect
 * and may go through binary or driver-specific representations.
 *
 * Implementations must round-trip: `decode(encode(v))` has to equal `v` for every value the field
 * can hold. A cursor anchor is compared against the column itself, so a value that comes back merely
 * close pages from the wrong row.
 *
 * A codec never sees a null: [SortField] carries a null through the cursor as a null. [decode] is
 * free to throw on text it cannot read; [SortField.decodeValue] reports that as an
 * [InvalidCursorException], since the text came out of a token a client sent.
 *
 * A framework integration is expected to ship codecs for the column types it knows and to accept
 * one for any other, see the `sortFieldRegistry` builder in the Exposed module.
 */
public interface SortCursorValueCodec<T : Any> {

    /** Renders [value] as cursor text. */
    public fun encode(value: T): String

    /** Reads [raw], as produced by [encode], back into a value. Throws if [raw] is not valid for this type. */
    public fun decode(raw: String): T
}
