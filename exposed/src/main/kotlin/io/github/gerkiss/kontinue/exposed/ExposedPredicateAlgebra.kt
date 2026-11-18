package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.ComparableComponent
import io.github.gerkiss.kontinue.core.PredicateAlgebra
import org.jetbrains.exposed.v1.core.Op
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.or

/** One term of the lexicographic comparison, in Exposed's own predicate type. */
internal typealias ExposedComponent = ComparableComponent<Op<Boolean>>

/** Everything the core predicate builder needs to know about Exposed predicates. */
internal object ExposedPredicateAlgebra : PredicateAlgebra<Op<Boolean>> {
    override fun and(left: Op<Boolean>, right: Op<Boolean>): Op<Boolean> = left and right
    override fun or(left: Op<Boolean>, right: Op<Boolean>): Op<Boolean> = left or right
}
