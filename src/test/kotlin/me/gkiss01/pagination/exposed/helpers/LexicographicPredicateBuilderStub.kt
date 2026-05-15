package me.gkiss01.pagination.exposed.helpers

import me.gkiss01.pagination.exposed.ComparableComponent
import me.gkiss01.pagination.exposed.LexicographicPredicateBuilder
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

