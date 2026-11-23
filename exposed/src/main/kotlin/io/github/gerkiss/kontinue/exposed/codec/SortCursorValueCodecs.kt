package io.github.gerkiss.kontinue.exposed.codec

import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.exposed.utils.qualifiedName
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
    val builtIn = builtInValueCodecFor(columnType) as SortCursorValueCodec<T>?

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
 * The codec table this module ships, keyed on Exposed column types.
 *
 * Kept file-private on purpose: a column type with no branch here has to come back out through
 * [requireSortCursorValueCodec] and its message, never as a silent null nobody checks.
 *
 * None of these codecs goes through Exposed's `ColumnType.valueToDB` / `valueFromDB` pair. Those
 * describe how a value is handed to the JDBC driver: they are asymmetric, they read
 * `currentDialect`, and several of them go through binary or driver-specific representations.
 *
 * Two things about how it is keyed are deliberate.
 *
 * It matches on the column type rather than on the Kotlin value class, because Exposed decides how a
 * value is stored per column type, and because several column types share a value class (every
 * `varchar`, `text` and `char` column is a `String`) while one value class can be stored several
 * ways (an enum by ordinal or by name).
 *
 * It matches the abstract base classes for dates and times rather than the concrete ones. Those
 * bases live in `exposed-core` and expose a symmetric conversion pair — `toLocalDate` /
 * `fromLocalDate` and friends — which every concrete implementation goes through. One codec per base
 * therefore covers `exposed-kotlin-datetime`, `exposed-java-time` and `exposed-jodatime` alike, and
 * this module needs none of them on its classpath.
 */
@OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
@Suppress(
    "UNCHECKED_CAST", // The temporal branches narrow an erased column type to its own value type.
    "CyclomaticComplexMethod" // One branch per supported column type: a table, not a decision tree.
)
private fun builtInValueCodecFor(type: IColumnType<*>): SortCursorValueCodec<Any>? = when (type) {
    // An auto-increment column stores exactly what its delegate stores; a transformed column stores
    // something else, so its codec is composed rather than substituted.
    is AutoIncColumnType<*> -> builtInValueCodecFor(type.delegate)
    is ColumnWithTransform<*, *> -> transformed(type)

    is ByteColumnType -> codec<Byte>({ it.toString() }, { it.toByte() })
    is UByteColumnType -> codec<UByte>({ it.toString() }, { it.toUByte() })
    is ShortColumnType -> codec<Short>({ it.toString() }, { it.toShort() })
    is UShortColumnType -> codec<UShort>({ it.toString() }, { it.toUShort() })
    is IntegerColumnType -> codec<Int>({ it.toString() }, { it.toInt() })
    is UIntegerColumnType -> codec<UInt>({ it.toString() }, { it.toUInt() })
    is LongColumnType -> codec<Long>({ it.toString() }, { it.toLong() })
    is ULongColumnType -> codec<ULong>({ it.toString() }, { it.toULong() })

    // Float.toString and Double.toString give the shortest text that parses back to the same value,
    // so this is exact rather than merely close.
    is FloatColumnType -> codec<Float>({ it.toString() }, { it.toFloat() })
    is DoubleColumnType -> codec<Double>({ it.toString() }, { it.toDouble() })

    // toPlainString keeps the scale and stays clear of scientific notation, so a DECIMAL(10,2)
    // reading of 11.50 comes back as 11.50 and not as 11.5 or 1.150E+1. Scale matters here:
    // BigDecimal equality is scale sensitive, and a cursor is compared by value.
    is DecimalColumnType -> codec<BigDecimal>({ it.toPlainString() }, { BigDecimal(it) })

    is CharacterColumnType -> codec<Char>({ it.toString() }, { it.single() })
    is StringColumnType -> codec<String>({ it }, { it })

    // Strict on the way in. Kotlin's String.toBoolean maps anything that is not "true" to false,
    // which would silently turn a corrupt cursor into a valid-looking query.
    is BooleanColumnType -> codec<Boolean>({ it.toString() }, { it.toStrictBoolean() })

    // Always the 36-character hex-and-dash form. What the driver is handed instead depends on the
    // dialect and is a 16-byte array on MySQL, MariaDB and SQLite.
    is UuidColumnType -> codec<Uuid>({ it.toHexDashString() }, { Uuid.parse(it) })
    is UUIDColumnType -> codec<JavaUUID>({ it.toString() }, { JavaUUID.fromString(it) })

    // By name for both storage strategies. The ordinal is a position in a source file and would
    // silently repoint an outstanding cursor when a constant is inserted in the middle.
    is EnumerationColumnType<*> -> enumCodec(type.klass)
    is EnumerationNameColumnType<*> -> enumCodec(type.klass)

    is LocalDateColumnType<*> -> (type as LocalDateColumnType<Any>).let { t ->
        codec({ t.toLocalDate(it).toString() }, { t.fromLocalDate(LocalDate.parse(it)) })
    }

    is LocalDateTimeColumnType<*> -> (type as LocalDateTimeColumnType<Any>).let { t ->
        codec({ t.toLocalDateTime(it).toString() }, { t.fromLocalDateTime(LocalDateTime.parse(it)) })
    }

    is LocalTimeColumnType<*> -> (type as LocalTimeColumnType<Any>).let { t ->
        codec({ t.toLocalTime(it).toString() }, { t.fromLocalTime(LocalTime.parse(it)) })
    }

    is InstantColumnType<*> -> (type as InstantColumnType<Any>).let { t ->
        codec({ t.toInstant(it).toString() }, { t.fromInstant(Instant.parse(it)) })
    }

    is OffsetDateTimeColumnType<*> -> (type as OffsetDateTimeColumnType<Any>).let { t ->
        codec({ t.toOffsetDateTime(it).toString() }, { t.fromOffsetDateTime(OffsetDateTime.parse(it)) })
    }

    is DurationColumnType<*> -> (type as DurationColumnType<Any>).let { t ->
        codec({ t.toDuration(it).toIsoString() }, { t.fromDuration(Duration.parseIsoString(it)) })
    }

    else -> null
}

private fun transformed(type: ColumnWithTransform<*, *>): SortCursorValueCodec<Any>? {
    @Suppress("UNCHECKED_CAST")
    val transform = type as ColumnWithTransform<Any, Any>
    val delegate = builtInValueCodecFor(transform.delegate) ?: return null

    return codec(
        { delegate.encode(transform.transformer.unwrap(it)) },
        { transform.transformer.wrap(delegate.decode(it)) }
    )
}

private fun enumCodec(klass: KClass<*>): SortCursorValueCodec<Any> {
    val byName = klass.java.enumConstants.filterIsInstance<Enum<*>>().associateBy { it.name }

    return codec<Enum<*>>(
        { it.name },
        { byName[it] ?: throw IllegalArgumentException("'$it' is not a constant of ${klass.simpleName}.") }
    )
}

/**
 * Returns a codec for a column whose values are [V]. The table is keyed on erased column types, so the
 * value arrives as [Any] and is narrowed here — a checked cast, because [V] is reified.
 */
private inline fun <reified V : Any> codec(
    crossinline onEncode: (V) -> String,
    crossinline onDecode: (String) -> V
): SortCursorValueCodec<Any> = object : SortCursorValueCodec<Any> {
    override fun encode(value: Any): String = onEncode(value as V)
    override fun decode(raw: String): Any = onDecode(raw)
}

private fun String.toStrictBoolean(): Boolean = when (this) {
    "true" -> true
    "false" -> false
    else -> throw IllegalArgumentException("'$this' is not 'true' or 'false'.")
}

// endregion
