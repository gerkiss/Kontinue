package me.gkiss01.pagination.core.cursor

import kotlinx.serialization.json.Json
import me.gkiss01.pagination.core.SortCursor
import me.gkiss01.pagination.core.SortCursorCodec
import kotlin.io.encoding.Base64

internal object DefaultSortCursorCodec : SortCursorCodec {
    private val json: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    override fun encode(cursor: SortCursor): String {
        val cursorDto = cursor.toSortCursorDto()
        val jsonString = json.encodeToString(SortCursorDto.serializer(), cursorDto)
        return Base64.UrlSafe.encode(jsonString.toByteArray(Charsets.UTF_8))
    }

    override fun decode(token: String): SortCursor? = runCatching {
        val jsonString = String(Base64.UrlSafe.decode(token), Charsets.UTF_8)
        val dto = json.decodeFromString(SortCursorDto.serializer(), jsonString)
        dto.toSortCursor()
    }.getOrNull()
}