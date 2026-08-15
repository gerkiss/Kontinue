package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorCodec

fun sortCursorCodecStub(
    block: SortCursorCodecStub.() -> Unit = {}
): SortCursorCodecStub = SortCursorCodecStub().apply(block)

class SortCursorCodecStub(
    var onEncode: (SortCursor) -> String = { _ ->
        error("SortCursorCodecStub.onEncode was not configured")
    },
    var onDecode: (String) -> SortCursor? = { _ ->
        error("SortCursorCodecStub.onDecode was not configured")
    }
) : SortCursorCodec {

    override fun encode(cursor: SortCursor): String =
        onEncode(cursor)

    override fun decode(token: String): SortCursor? =
        onDecode(token)
}