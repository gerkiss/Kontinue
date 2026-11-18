package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.core.SortFieldValueMapper
import io.github.gerkiss.kontinue.exposed.utils.qualifiedName
import org.jetbrains.exposed.v1.core.Column

/**
 * Maps one column's values to and from cursor text through the [CursorValueCodec] it was declared
 * with, and turns anything the codec rejects into an [InvalidCursorException].
 */
internal class ColumnBoundValueMapper<T : Comparable<T>>(
    val column: Column<T?>,
    val codec: CursorValueCodec<T>
) : SortFieldValueMapper<T> {

    @Suppress("TooGenericExceptionCaught") // A codec may throw anything on bad text; only Error passes.
    override fun fromString(value: String?): T? = value?.let {
        try {
            codec.decode(it)
        } catch (e: Exception) {
            throw InvalidCursorException(
                "Cursor value '$it' is not valid for '${column.qualifiedName}'. Reason: ${e.message}",
                cause = e
            )
        }
    }

    override fun toString(value: T?): String? = value?.let { codec.encode(it) }
}

/** Returns this mapper as the column-bound one this module builds. Every mapper this module builds is one. */
@Suppress("UNCHECKED_CAST")
internal fun <T : Comparable<T>> SortFieldValueMapper<T>.exposedColumnBoundValueMapper(): ColumnBoundValueMapper<T> =
    this as? ColumnBoundValueMapper<T>
        ?: throw IllegalArgumentException(
            "Sort field value mapper of type '${this::class.simpleName ?: this::class.java.name}' " +
                "is not bound to an Exposed column. Declare sort fields through the Exposed registry builder."
        )
