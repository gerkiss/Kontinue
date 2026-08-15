package io.github.gerkiss.kontinue.core.cursor

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorCodec
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

public object DefaultSortCursorCodec : SortCursorCodec {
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