package io.github.gerkiss.kontinue.core

/**
 * A framework integration's handle on whatever a sort field reads from — a column, an expression, a
 * computed value.
 *
 * Core never looks inside one. It hands references back to the integration that made them: to
 * [SortFieldReferenceResolver] to read a row, and to the integration's own query building to order
 * and compare by. That is what keeps core free of any one framework's notion of a column.
 *
 * Only [isNullable] matters to core, because it decides whether the field's null rows have to be
 * placed in the ordering, and whether a null pivot value is a legal cursor anchor or a corrupt one.
 */
public interface SortFieldReference<T : Comparable<T>> {

    /** Whether the underlying value can be null. A property of the schema, not of any one row. */
    public val isNullable: Boolean
}
