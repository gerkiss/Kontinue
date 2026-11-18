package io.github.gerkiss.kontinue.core

/**
 * Translates one sort field's values to and from the text that travels inside a cursor.
 *
 * Two things are expected of an implementation.
 *
 * It must round-trip: `fromString(toString(v))` has to equal `v` for every value the field can
 * hold. A cursor anchor is compared against the column itself, so a value that comes back merely
 * close to what went in pages from the wrong row.
 *
 * It must carry null through unchanged in both directions. A nullable field anchors on a null, and
 * a null is all core has to tell that apart from a value it failed to read.
 *
 * [fromString] is free to throw on text it cannot read. A framework integration is expected to report
 * that as an [InvalidCursorException], since the text came out of a token a client sent.
 */
public interface SortFieldValueMapper<T> {

    /** Reads cursor text back into the field's own type, or returns null for a null [value]. */
    public fun fromString(value: String?): T?

    /** Renders [value] as cursor text, or returns null for a null [value]. */
    public fun toString(value: T?): String?
}
