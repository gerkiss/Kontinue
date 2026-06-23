package me.gkiss01.pagination.core

public interface SortCursorCodec {
    public fun encode(cursor: SortCursor): String
    public fun decode(token: String): SortCursor?
}