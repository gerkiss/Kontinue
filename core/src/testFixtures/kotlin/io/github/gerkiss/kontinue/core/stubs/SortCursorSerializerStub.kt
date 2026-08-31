package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorSerializer

fun sortCursorSerializerStub(
    block: SortCursorSerializerStub.() -> Unit = {}
): SortCursorSerializerStub = SortCursorSerializerStub().apply(block)

class SortCursorSerializerStub(
    var onSerialize: (SortCursor) -> String = { _ ->
        error("SortCursorSerializerStub.onSerialize was not configured")
    },
    var onDeserialize: (String) -> SortCursor? = { _ ->
        error("SortCursorSerializerStub.onDeserialize was not configured")
    }
) : SortCursorSerializer {

    override fun serialize(cursor: SortCursor): String =
        onSerialize(cursor)

    override fun deserialize(token: String): SortCursor? =
        onDeserialize(token)
}
