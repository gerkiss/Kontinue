package me.gkiss01.pagination.core.cursor

import kotlinx.serialization.json.Json
import me.gkiss01.pagination.core.SortCursor
import me.gkiss01.pagination.core.SortCursorCodec
import java.util.*

internal object DefaultSortCursorCodec : SortCursorCodec {
    private val json: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    override fun encode(cursor: SortCursor): String {
        val cursorDto = cursor.toSortCursorDto()
        val jsonString = json.encodeToString(SortCursorDto.serializer(), cursorDto)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(jsonString.toByteArray(Charsets.UTF_8))
    }

    override fun decode(token: String): SortCursor? = runCatching {
        val jsonString = String(Base64.getUrlDecoder().decode(token), Charsets.UTF_8)
        val dto = json.decodeFromString(SortCursorDto.serializer(), jsonString)
        dto.toSortCursor()
    }.getOrNull()
}