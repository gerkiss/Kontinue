package io.github.gerkiss.kontinue.core.stubs

import io.github.gerkiss.kontinue.core.SortCursorValueCodec

fun <T : Any> sortCursorValueCodecStub(
    block: SortCursorValueCodecStub<T>.() -> Unit = {}
): SortCursorValueCodecStub<T> = SortCursorValueCodecStub<T>().apply(block)

class SortCursorValueCodecStub<T : Any>(
    var onEncode: (T) -> String = { _ ->
        error("SortCursorValueCodecStub.onEncode was not configured")
    },
    var onDecode: (String) -> T = { _ ->
        error("SortCursorValueCodecStub.onDecode was not configured")
    }
) : SortCursorValueCodec<T> {

    override fun encode(value: T): String = onEncode(value)

    override fun decode(raw: String): T = onDecode(raw)
}

fun <T : Any> toStringValueCodec(decode: (String) -> T) = sortCursorValueCodecStub<T> {
    onEncode = { it.toString() }
    onDecode = decode
}
