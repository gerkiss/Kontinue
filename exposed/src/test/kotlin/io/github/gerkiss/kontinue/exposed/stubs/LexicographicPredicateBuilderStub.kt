package io.github.gerkiss.kontinue.exposed.stubs

import io.github.gerkiss.kontinue.exposed.ComparableComponent
import io.github.gerkiss.kontinue.exposed.LexicographicPredicateBuilder
import org.jetbrains.exposed.v1.core.Op

internal fun lexicographicPredicateBuilderStub(
    block: LexicographicPredicateBuilderStub.() -> Unit = {}
): LexicographicPredicateBuilderStub = LexicographicPredicateBuilderStub().apply(block)

internal class LexicographicPredicateBuilderStub(
    var onBuild: (List<ComparableComponent>) -> Op<Boolean> = { _ ->
        error("LexicographicPredicateBuilderStub.onBuild was not configured")
    }
) : LexicographicPredicateBuilder {

    override fun build(components: List<ComparableComponent>): Op<Boolean> =
        onBuild(components)
}

