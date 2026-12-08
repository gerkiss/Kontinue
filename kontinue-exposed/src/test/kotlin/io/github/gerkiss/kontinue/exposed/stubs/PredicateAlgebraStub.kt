package io.github.gerkiss.kontinue.exposed.stubs

import io.github.gerkiss.kontinue.core.PredicateAlgebra
import org.jetbrains.exposed.v1.core.Op

internal fun predicateAlgebraStub(
    block: PredicateAlgebraStub.() -> Unit = {}
): PredicateAlgebraStub = PredicateAlgebraStub().apply(block)

internal class PredicateAlgebraStub(
    var onAnd: (Op<Boolean>, Op<Boolean>) -> Op<Boolean> = { _, _ ->
        error("PredicateAlgebraStub.onAnd was not configured")
    },
    var onOr: (Op<Boolean>, Op<Boolean>) -> Op<Boolean> = { _, _ ->
        error("PredicateAlgebraStub.onOr was not configured")
    }
) : PredicateAlgebra<Op<Boolean>> {

    override fun and(left: Op<Boolean>, right: Op<Boolean>): Op<Boolean> = onAnd(left, right)

    override fun or(left: Op<Boolean>, right: Op<Boolean>): Op<Boolean> = onOr(left, right)
}
