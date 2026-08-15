package io.github.gerkiss.kontinue.exposed.stubs

import io.github.gerkiss.kontinue.core.NullSortOrder
import io.github.gerkiss.kontinue.exposed.NullFlagSpec
import io.github.gerkiss.kontinue.exposed.NullFlagSpecBuilder
import org.jetbrains.exposed.v1.core.Column

internal fun nullFlagSpecBuilderStub(
    block: NullFlagSpecBuilderStub.() -> Unit = {}
): NullFlagSpecBuilderStub = NullFlagSpecBuilderStub().apply(block)

internal class NullFlagSpecBuilderStub(
    var onBuild: (Column<*>, NullSortOrder, Any?) -> NullFlagSpec = { _, _, _ ->
        error("NullFlagSpecBuilderStub.onBuild was not configured")
    }
) : NullFlagSpecBuilder {

    override fun build(column: Column<*>, sortOrder: NullSortOrder, pivotValue: Any?): NullFlagSpec =
        onBuild(column, sortOrder, pivotValue)
}

