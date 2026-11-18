package io.github.gerkiss.kontinue.core

/**
 * One term of a lexicographic comparison, expressed in the framework's own predicate type [P].
 *
 * A framework integration implements this over its columns. One sort field may need more than one
 * component: a nullable column contributes a flag saying whether the value is null, and then the
 * value itself, because a plain `column > pivot` would silently drop the null rows.
 */
public interface ComparableComponent<P : Any> {

    /** Returns the predicate that this component's value equals the pivot row's. */
    public fun eq(): P

    /**
     * Returns the predicate that this component's value comes strictly after the pivot row's.
     *
     * Returns null when there is no such comparison to make, which is not the same as a comparison
     * that happens to be false. The case that produces it is a pivot value of null: nothing is strictly
     * after null, and in SQL `column > NULL` is unknown rather than false. Such a component orders
     * nothing on its own, and so contributes no term of its own to the predicate — but its [eq]
     * still prefixes every term that follows, because rows matching it are ordered by what comes
     * after it.
     */
    public fun after(): P?
}

/** How the framework's predicates combine. Nothing else about [P] is assumed. */
public interface PredicateAlgebra<P : Any> {

    /** Returns a predicate that holds when both [left] and [right] hold. */
    public fun and(left: P, right: P): P

    /** Returns a predicate that holds when either [left] or [right] holds. */
    public fun or(left: P, right: P): P
}

/**
 * Builds the "is after the pivot row" predicate that narrows a page to the rows following a cursor.
 *
 * The components are the composite sort order, outermost first, and the predicate holds for exactly
 * the rows that come strictly after the pivot row in that order. A component whose
 * [ComparableComponent.after] is null orders nothing on its own, but rows tied on it are still
 * ordered by what follows.
 *
 * When nothing narrows the rows, [build] returns null rather than a predicate that is always true,
 * and the caller is expected to leave its WHERE clause alone rather than add a tautology to it.
 */
public interface LexicographicPredicateBuilder<P : Any> {

    /**
     * Returns the predicate that holds for exactly the rows after the pivot row, or null when no
     * component orders anything.
     *
     * @param components The composite sort order, outermost first
     */
    public fun build(components: List<ComparableComponent<P>>): P?
}

/**
 * An `OR` of one term per component, folded with [algebra]. Each term says that every
 * component before it matches the pivot exactly and that this one is the one that breaks the tie:
 *
 * ```
 * c0.after()
 * OR (c0.eq() AND c1.after())
 * OR (c0.eq() AND c1.eq() AND c2.after())
 * OR ...
 * ```
 *
 * A component whose [ComparableComponent.after] is null contributes no term of its own, but its
 * [ComparableComponent.eq] still prefixes every term after it. When no term survives, the result is
 * null.
 *
 * For an ordering of `name ASC` and `score ASC NULLS_LAST`, where `score` is nullable and the pivot
 * row holds `('Alice', 3.14)`, the components are the name, then the score's null flag, then the
 * score, and the predicate is:
 *
 * ```sql
 * name > 'Alice'
 * OR (name = 'Alice' AND scoreNullFlag > 0)
 * OR (name = 'Alice' AND scoreNullFlag = 0 AND score > 3.14)
 * ```
 */
public class DefaultLexicographicPredicateBuilder<P : Any>(
    private val algebra: PredicateAlgebra<P>
) : LexicographicPredicateBuilder<P> {

    override fun build(components: List<ComparableComponent<P>>): P? {
        var disjunction: P? = null

        for (i in components.indices) {
            var conjunction = components[i].after() ?: continue

            for (j in i - 1 downTo 0) {
                conjunction = algebra.and(components[j].eq(), conjunction)
            }

            disjunction = disjunction?.let { algebra.or(it, conjunction) } ?: conjunction
        }

        return disjunction
    }
}
