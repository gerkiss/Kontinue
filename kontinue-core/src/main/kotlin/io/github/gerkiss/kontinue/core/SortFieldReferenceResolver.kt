package io.github.gerkiss.kontinue.core

/**
 * Reads sort field values out of one result row, so that the cursor for the next page can be built
 * from the row this page ended on.
 *
 * A framework integration implements this over its own row type and resolves each
 * [SortFieldReference] it recognises — see `ResultRowReferenceResolver` in the Exposed module.
 * [resolve] takes no row, so one resolver represents one row.
 */
public interface SortFieldReferenceResolver {

    /** Returns that row's value for [reference], or null where the row holds none. */
    public fun <T : Comparable<T>> resolve(reference: SortFieldReference<T>): T?
}
