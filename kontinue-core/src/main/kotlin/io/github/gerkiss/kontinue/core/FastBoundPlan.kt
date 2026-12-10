package io.github.gerkiss.kontinue.core

/**
 * Which leading fields of a bound plan Fast mode bounds, and in which direction.
 *
 * The bound is redundant: every row from the pivot onwards satisfies it, so it selects nothing more,
 * but a database can start an index range scan from it, where the cursor's `OR` chain alone is only a
 * filter. The framework integration renders it, `>=` for an ascending sort and `<=` for a descending
 * one, over all [fields] as one row value or over the first field alone.
 *
 * The fields are the plan's leading fields that share its first direction and can be compared with
 * the pivot: one that is not nullable, or a nullable one whose pivot is not null while nulls sort
 * first. Only [over] builds one, and it chooses the fields.
 */
public class FastBoundPlan internal constructor(
    public val fields: List<BoundSortField<*>>,
    public val direction: SortDirection
) {

    public companion object {

        /** Returns the bound for [plan], or null when not even its first field can be bounded. */
        public fun over(plan: BoundSortPlan, nullSortOrder: NullSortOrder): FastBoundPlan? {
            val direction = plan.fields.firstOrNull()?.sort?.direction ?: return null
            val covered = plan.fields.takeWhile { it.sort.direction == direction && it.canBeBounded(nullSortOrder) }

            return if (covered.isEmpty()) null else FastBoundPlan(covered, direction)
        }

        private fun BoundSortField<*>.canBeBounded(nullSortOrder: NullSortOrder): Boolean =
            !field.reference.isNullable || (nullSortOrder == NullSortOrder.NULLS_FIRST && pivotValue != null)
    }
}
