package me.gkiss01.pagination.core

interface SortCursorCodec {
    fun encode(cursor: SortCursor): String
    fun decode(token: String): SortCursor?
}