package io.github.gerkiss.kontinue.core

/**
 * One sort of a [SortPlan], bound to the registered field it names.
 *
 * @param sort The plan's sort, carrying the pivot value as cursor text
 * @param field The registered field the sort's name resolved to
 */
public data class BoundSortField<T : Comparable<T>>(
    val sort: SortSpec,
    val field: SortField<T>
) {
    /** The sort's pivot value, decoded into the field's own type. */
    val pivotValue: T? get() = this.field.decodeValue(sort.pivotValue)
}
