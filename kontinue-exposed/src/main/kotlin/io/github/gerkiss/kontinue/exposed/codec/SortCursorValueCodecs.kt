@file:Suppress("TooManyFunctions") // One small codec per Exposed date and time base.

package io.github.gerkiss.kontinue.exposed.codec

import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.core.SortCursorValueCodecs
import io.github.gerkiss.kontinue.exposed.qualifiedName
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.exposed.v1.core.AutoIncColumnType
import org.jetbrains.exposed.v1.core.BooleanColumnType
import org.jetbrains.exposed.v1.core.ByteColumnType
import org.jetbrains.exposed.v1.core.CharacterColumnType
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.ColumnWithTransform
import org.jetbrains.exposed.v1.core.DecimalColumnType
import org.jetbrains.exposed.v1.core.DoubleColumnType
import org.jetbrains.exposed.v1.core.EnumerationColumnType
import org.jetbrains.exposed.v1.core.EnumerationNameColumnType
import org.jetbrains.exposed.v1.core.FloatColumnType
import org.jetbrains.exposed.v1.core.IColumnType
import org.jetbrains.exposed.v1.core.IntegerColumnType
import org.jetbrains.exposed.v1.core.LongColumnType
import org.jetbrains.exposed.v1.core.ShortColumnType
import org.jetbrains.exposed.v1.core.StringColumnType
import org.jetbrains.exposed.v1.core.UByteColumnType
import org.jetbrains.exposed.v1.core.UIntegerColumnType
import org.jetbrains.exposed.v1.core.ULongColumnType
import org.jetbrains.exposed.v1.core.UShortColumnType
import org.jetbrains.exposed.v1.core.UuidColumnType
import org.jetbrains.exposed.v1.core.datetime.DurationColumnType
import org.jetbrains.exposed.v1.core.datetime.InstantColumnType
import org.jetbrains.exposed.v1.core.datetime.LocalDateColumnType
import org.jetbrains.exposed.v1.core.datetime.LocalDateTimeColumnType
import org.jetbrains.exposed.v1.core.datetime.LocalTimeColumnType
import org.jetbrains.exposed.v1.core.datetime.OffsetDateTimeColumnType
import org.jetbrains.exposed.v1.core.java.UUIDColumnType
import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.reflect.KClass
import kotlin.time.Duration
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import java.util.UUID as JavaUUID

// region resolution

/**
 * Returns the codec for [this] column, or throws with a message describing what to do about it.
 *
 * This runs while the sort field registry is being built, which for the usual `object Table`
 * declaration means at class initialisation — so an unsupported column type is reported when the
 * application starts rather than when a client asks for the second page. The JVM wraps a
 * failure at that point in an `ExceptionInInitializerError`, with this message on its cause.
 */
internal fun <T : Comparable<T>> Column<T?>.requireSortCursorValueCodec(): SortCursorValueCodec<T> {
    // The codec was chosen from this column's own type, so it reads and writes the values this
    // column holds. The compiler just cannot prove it.
    @Suppress("UNCHECKED_CAST")
    val builtIn = columnType.builtInValueCodec() as SortCursorValueCodec<T>?

    return builtIn
        ?: throw IllegalArgumentException(
            "Column '$qualifiedName' cannot be used as a sort field because there is no built-in " +
                "cursor value codec for ${columnType::class.simpleName}, so its values could not " +
                "be written into a cursor and read back. Supply one:\n" +
                "    field($name, valueCodec = myValueCodec)\n" +
                "where myValueCodec implements SortCursorValueCodec."
        )
}

// endregion

// region built-in codecs

/**
 * Returns the built-in codec for a column of this type, or null when none applies.
 *
 * It matches on the column type rather than on the Kotlin value class, because Exposed decides how a
 * value is stored per column type, and because several column types share a value class (every
 * `varchar`, `text` and `char` column is a `String`) while one value class can be stored several
 * ways (an enum by ordinal or by name).
 *
 * None of these codecs goes through Exposed's `ColumnType.valueToDB` / `valueFromDB` pair. Those
 * describe how a value is handed to the JDBC driver: they are asymmetric, they read
 * `currentDialect`, and several of them go through binary or driver-specific representations.
 */
// Exposed declares these column types over a nullable T, so a star-projected one is narrowed to Any,
// the class its values erase to, before its typed codec is built.
@Suppress("UNCHECKED_CAST")
private fun IColumnType<*>.builtInValueCodec(): SortCursorValueCodec<*>? = when (this) {
    // An auto-increment column stores exactly what its delegate stores.
    is AutoIncColumnType<*> -> delegate.builtInValueCodec()
    is ColumnWithTransform<*, *> -> (this as ColumnWithTransform<Any, Any>).valueCodec()

    // The date and time bases in exposed-core, rather than the concrete column types. Every concrete
    // implementation goes through the base's conversion pair, so one branch per base covers
    // exposed-kotlin-datetime, exposed-java-time and exposed-jodatime alike.
    is LocalDateColumnType<*> -> (this as LocalDateColumnType<Any>).valueCodec()
    is LocalDateTimeColumnType<*> -> (this as LocalDateTimeColumnType<Any>).valueCodec()
    is LocalTimeColumnType<*> -> (this as LocalTimeColumnType<Any>).valueCodec()
    is InstantColumnType<*> -> (this as InstantColumnType<Any>).valueCodec()
    is OffsetDateTimeColumnType<*> -> (this as OffsetDateTimeColumnType<Any>).valueCodec()
    is DurationColumnType<*> -> (this as DurationColumnType<Any>).valueCodec()

    else -> valueClass()?.let(SortCursorValueCodecs::builtInFor)
}

/** Returns the class of the values a column of this type holds, for the types that hold one fixed class. */
@OptIn(ExperimentalUuidApi::class)
@Suppress("CyclomaticComplexMethod") // One branch per supported column type: a table, not a decision tree.
private fun IColumnType<*>.valueClass(): KClass<*>? = when (this) {
    is ByteColumnType -> Byte::class
    is UByteColumnType -> UByte::class
    is ShortColumnType -> Short::class
    is UShortColumnType -> UShort::class
    is IntegerColumnType -> Int::class
    is UIntegerColumnType -> UInt::class
    is LongColumnType -> Long::class
    is ULongColumnType -> ULong::class
    is FloatColumnType -> Float::class
    is DoubleColumnType -> Double::class
    is DecimalColumnType -> BigDecimal::class
    is CharacterColumnType -> Char::class
    is StringColumnType -> String::class
    is BooleanColumnType -> Boolean::class
    is UuidColumnType -> Uuid::class
    is UUIDColumnType -> JavaUUID::class
    // Both storage strategies, by ordinal and by name, go into the cursor by name.
    is EnumerationColumnType<*> -> klass
    is EnumerationNameColumnType<*> -> klass
    else -> null
}

/** A transformed column stores what its delegate stores, so its codec wraps the delegate's. */
private fun <Unwrapped : Any, Wrapped : Any> ColumnWithTransform<Unwrapped, Wrapped>.valueCodec():
    SortCursorValueCodec<Wrapped>? {
    // The delegate's codec was chosen from the delegate's own type, so it reads and writes Unwrapped.
    @Suppress("UNCHECKED_CAST")
    val delegateValueCodec = delegate.builtInValueCodec() as SortCursorValueCodec<Unwrapped>?

    return delegateValueCodec?.through(transformer::unwrap, transformer::wrap)
}

private fun <T : Any> LocalDateColumnType<T>.valueCodec(): SortCursorValueCodec<T>? =
    SortCursorValueCodecs.builtInFor(LocalDate::class)?.through(::toLocalDate, ::fromLocalDate)

private fun <T : Any> LocalDateTimeColumnType<T>.valueCodec(): SortCursorValueCodec<T>? =
    SortCursorValueCodecs.builtInFor(LocalDateTime::class)?.through(::toLocalDateTime, ::fromLocalDateTime)

private fun <T : Any> LocalTimeColumnType<T>.valueCodec(): SortCursorValueCodec<T>? =
    SortCursorValueCodecs.builtInFor(LocalTime::class)?.through(::toLocalTime, ::fromLocalTime)

@OptIn(ExperimentalTime::class)
private fun <T : Any> InstantColumnType<T>.valueCodec(): SortCursorValueCodec<T>? =
    SortCursorValueCodecs.builtInFor(Instant::class)?.through(::toInstant, ::fromInstant)

private fun <T : Any> OffsetDateTimeColumnType<T>.valueCodec(): SortCursorValueCodec<T>? =
    SortCursorValueCodecs.builtInFor(OffsetDateTime::class)?.through(::toOffsetDateTime, ::fromOffsetDateTime)

private fun <T : Any> DurationColumnType<T>.valueCodec(): SortCursorValueCodec<T>? =
    SortCursorValueCodecs.builtInFor(Duration::class)?.through(::toDuration, ::fromDuration)

/** Returns a codec for the values [toValue] turns into this codec's values and [fromValue] turns back. */
private fun <V : Any, T : Any> SortCursorValueCodec<V>.through(
    toValue: (T) -> V,
    fromValue: (V) -> T
): SortCursorValueCodec<T> {
    val valueCodec = this

    return object : SortCursorValueCodec<T> {
        override fun encode(value: T): String = valueCodec.encode(toValue(value))
        override fun decode(raw: String): T = fromValue(valueCodec.decode(raw))
    }
}

// endregion
