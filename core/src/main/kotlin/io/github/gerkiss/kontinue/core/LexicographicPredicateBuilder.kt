package io.github.gerkiss.kontinue.core

/**
 * One term of a lexicographic comparison, expressed in the framework's own predicate type [P].
 *
 * A framework integration implements this over its columns. Note that one sort field may need more
 * than one component: a nullable column contributes a flag saying whether the value is null, and
 * then the value itself, because a plain `column > pivot` would silently drop the null rows.
 */
public interface ComparableComponent<P : Any> {

    /** This component's value equals the pivot row's. */
    public fun eq(): P

    /**
     * This component's value comes strictly after the pivot row's.
     *
     * Null when there is no such comparison to make, which is not the same as a comparison that
     * happens to be false. The case that produces it is a pivot value of null: nothing is strictly
     * after null, and in SQL `column > NULL` is unknown rather than false. Such a component orders
     * nothing on its own, and so contributes no term of its own to the predicate — but its [eq]
     * still prefixes every term that follows, because rows matching it are ordered by what comes
     * after it.
     */
    public fun after(): P?
}

/** How the framework's predicates combine. Nothing else about [P] is assumed. */
public interface PredicateAlgebra<P : Any> {
    public fun and(left: P, right: P): P
    public fun or(left: P, right: P): P
}

/**
 * Builds a lexicographic "is after" predicate over an ordered list of [ComparableComponent]s.
 *
 * Given components [c₀, c₁, ..., cₙ], the predicate expresses:
 * "the current row comes strictly after the pivot row in the composite sort order."
 *
 * The formula is a disjunction of conjunctions, one per component:
 *
 *   (c₀.after())
 *   OR (c₀.eq() AND c₁.after())
 *   OR (c₀.eq() AND c₁.eq() AND c₂.after())
 *   OR ...
 *
 * Each term reads as: "all preceding columns match the pivot exactly, and this column is strictly
 * after."
 *
 * **Dropped terms:** if a component's [ComparableComponent.after] is null, its own disjunct is
 * skipped. Its [ComparableComponent.eq] still participates as a prefix in every later term, because
 * rows matching on that column can still be ordered by the ones that follow.
 *
 * **No predicate:** if no disjunct survives, the result is null rather than a predicate that is
 * always true. There is nothing to narrow the query by, and the caller is expected to leave its
 * WHERE clause alone rather than emit a tautology.
 *
 * Example — two sort fields: `name ASC` (non-nullable), `score ASC NULLS_LAST` (nullable,
 * pivot = 3.14), where the nullable field contributes a null flag and then its value:
 *
 *   Components: [nameValue, scoreNullFlag, scoreValue]
 *
 *   Predicate:
 *     (name > 'Alice')
 *     OR (name = 'Alice' AND scoreNullFlag > 0)
 *     OR (name = 'Alice' AND scoreNullFlag = 0 AND score > 3.14)
 */
public interface LexicographicPredicateBuilder<P : Any> {
    public fun build(components: List<ComparableComponent<P>>): P?
}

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
