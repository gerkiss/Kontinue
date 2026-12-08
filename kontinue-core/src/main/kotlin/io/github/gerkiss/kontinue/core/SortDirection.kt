package io.github.gerkiss.kontinue.core

/**
 * Which way a sort field runs.
 *
 * [value] is part of the wire format rather than a label: it is the spelling a client writes in a
 * sort value such as "title,desc", and the spelling a cursor token carries. Incoming text is read
 * case-insensitively, but this is what is written back.
 */
public enum class SortDirection(public val value: String) {

    /** Smallest first. */
    ASC("asc"),

    /** Largest first. */
    DESC("desc")
}
