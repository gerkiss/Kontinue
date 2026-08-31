package io.github.gerkiss.kontinue.exposed.stubs

import io.github.gerkiss.kontinue.core.LexicographicPredicateBuilder
import io.github.gerkiss.kontinue.exposed.ExposedComponent
import org.jetbrains.exposed.v1.core.Op

internal fun lexicographicPredicateBuilderStub(
    block: LexicographicPredicateBuilderStub.() -> Unit = {}
): LexicographicPredicateBuilderStub = LexicographicPredicateBuilderStub().apply(block)

internal class LexicographicPredicateBuilderStub(
    var onBuild: (List<ExposedComponent>) -> Op<Boolean>? = { _ ->
        error("LexicographicPredicateBuilderStub.onBuild was not configured")
    }
) : LexicographicPredicateBuilder<Op<Boolean>> {

    override fun build(components: List<ExposedComponent>): Op<Boolean>? =
        onBuild(components)
}
