package io.github.gerkiss.kontinue.exposed.stubs

import io.github.gerkiss.kontinue.exposed.CursorValueCodec

internal fun <T : Any> cursorValueCodecStub(
    block: CursorValueCodecStub<T>.() -> Unit = {}
): CursorValueCodecStub<T> = CursorValueCodecStub<T>().apply(block)

internal class CursorValueCodecStub<T : Any>(
    var onEncode: (T) -> String = { _ ->
        error("CursorValueCodecStub.onEncode was not configured")
    },
    var onDecode: (String) -> T = { _ ->
        error("CursorValueCodecStub.onDecode was not configured")
    }
) : CursorValueCodec<T> {

    override fun encode(value: T): String = onEncode(value)

    override fun decode(raw: String): T = onDecode(raw)
}
