package io.github.gerkiss.kontinue.core

public interface SortCursorCodec {
    public fun encode(cursor: SortCursor): String
    public fun decode(token: String): SortCursor?
}