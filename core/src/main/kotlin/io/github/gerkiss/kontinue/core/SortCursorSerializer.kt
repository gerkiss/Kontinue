package io.github.gerkiss.kontinue.core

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
