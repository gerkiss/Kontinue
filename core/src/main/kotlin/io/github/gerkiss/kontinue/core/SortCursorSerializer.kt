package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.cursor.SortCursorDto
import io.github.gerkiss.kontinue.core.cursor.toSortCursor
import io.github.gerkiss.kontinue.core.cursor.toSortCursorDto
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64

/**
 * Turns a [SortCursor] into the opaque token handed to a client, and back.
 *
 * This is the whole cursor, not a single value: it decides the token's wire format, and with it
 * whether the token is merely opaque or also signed, encrypted or compressed. What a single sort
 * value looks like *inside* that token is decided one level down, by the framework integration —
 * see `CursorValueCodec` in the Exposed module.
 *
 * [deserialize] returns null for a token this serializer cannot read, which the caller turns into
 * an [InvalidCursorException]. Implementations must round-trip: `deserialize(serialize(c))` has to
 * equal `c`.
 */
public interface SortCursorSerializer {

    /** Renders [cursor] as the token a client receives. */
    public fun serialize(cursor: SortCursor): String

    /** Reads back a token produced by [serialize], or null if this serializer cannot read it. */
    public fun deserialize(token: String): SortCursor?
}

/** JSON, then URL-safe Base64. Opaque to a client, but neither signed nor encrypted. */
public object DefaultSortCursorSerializer : SortCursorSerializer {
    private val json: Json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    override fun serialize(cursor: SortCursor): String {
        val cursorDto = cursor.toSortCursorDto()
        val jsonString = json.encodeToString(SortCursorDto.serializer(), cursorDto)
        return Base64.UrlSafe.encode(jsonString.toByteArray(Charsets.UTF_8))
    }

    override fun deserialize(token: String): SortCursor? = runCatching {
        val jsonString = String(Base64.UrlSafe.decode(token), Charsets.UTF_8)
        val dto = json.decodeFromString(SortCursorDto.serializer(), jsonString)
        dto.toSortCursor()
    }.getOrNull()
}
