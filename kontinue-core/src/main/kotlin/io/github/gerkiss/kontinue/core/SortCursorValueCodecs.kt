package io.github.gerkiss.kontinue.core

import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.reflect.KClass
import kotlin.time.Duration
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import java.time.Duration as JavaDuration
import java.time.Instant as JavaInstant
import java.time.LocalDate as JavaLocalDate
import java.time.LocalDateTime as JavaLocalDateTime
import java.time.LocalTime as JavaLocalTime
import java.util.UUID as JavaUUID
import kotlinx.datetime.LocalDate as KotlinLocalDate
import kotlinx.datetime.LocalDateTime as KotlinLocalDateTime
import kotlinx.datetime.LocalTime as KotlinLocalTime

/**
 * The cursor value codecs Kontinue ships, looked up by the class of the values they read and write.
 *
 * Covers the whole numbers, signed and unsigned; [Float], [Double] and [BigDecimal]; [Char], [String]
 * and [Boolean]; [Uuid] and [java.util.UUID]; every enum; and the dates, times, instants and durations
 * of kotlinx-datetime, `kotlin.time` and `java.time`.
 *
 * The text each codec writes is the cursor's wire format: a cursor handed out by one version of this
 * library has to stay readable by the next one.
 */
public object SortCursorValueCodecs {

    /** Returns the codec Kontinue ships for values of [valueClass], or null when it ships none. */
    public fun <T : Any> builtInFor(valueClass: KClass<T>): SortCursorValueCodec<T>? {
        val valueCodec = if (valueClass.java.isEnum) enumCodec(valueClass) else byValueClass[valueClass]

        // Every codec is registered under the class of the values it reads and writes.
        @Suppress("UNCHECKED_CAST")
        return valueCodec as SortCursorValueCodec<T>?
    }

    @OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
    private val byValueClass: Map<KClass<*>, SortCursorValueCodec<*>> = mapOf(
        Byte::class to codec(Byte::toString, String::toByte),
        UByte::class to codec(UByte::toString, String::toUByte),
        Short::class to codec(Short::toString, String::toShort),
        UShort::class to codec(UShort::toString, String::toUShort),
        Int::class to codec(Int::toString, String::toInt),
        UInt::class to codec(UInt::toString, String::toUInt),
        Long::class to codec(Long::toString, String::toLong),
        ULong::class to codec(ULong::toString, String::toULong),

        // Float.toString and Double.toString give the shortest text that parses back to the same value,
        // so this is exact rather than merely close.
        Float::class to codec(Float::toString, String::toFloat),
        Double::class to codec(Double::toString, String::toDouble),

        // toPlainString keeps the scale and stays clear of scientific notation, so a DECIMAL(10,2)
        // reading of 11.50 comes back as 11.50 and not as 11.5 or 1.150E+1. Scale matters here:
        // BigDecimal equality is scale sensitive, and a cursor is compared by value.
        BigDecimal::class to codec(BigDecimal::toPlainString, ::BigDecimal),

        Char::class to codec(Char::toString, String::single),
        String::class to codec(String::toString, String::toString),

        // Strict on the way in. Kotlin's String.toBoolean maps anything that is not "true" to false,
        // which would silently turn a corrupt cursor into a valid-looking query.
        Boolean::class to codec(Boolean::toString, ::toStrictBoolean),

        // Always the 36-character hex-and-dash form, never a driver's binary representation.
        Uuid::class to codec(Uuid::toHexDashString, Uuid::parse),
        JavaUUID::class to codec(JavaUUID::toString, JavaUUID::fromString),

        // ISO-8601 throughout, carrying nanoseconds and a written offset, so that neither precision nor
        // the offset is left to the JVM's own zone on the way back.
        KotlinLocalDate::class to codec(KotlinLocalDate::toString, KotlinLocalDate::parse),
        KotlinLocalDateTime::class to codec(KotlinLocalDateTime::toString, KotlinLocalDateTime::parse),
        KotlinLocalTime::class to codec(KotlinLocalTime::toString, KotlinLocalTime::parse),
        Instant::class to codec(Instant::toString, Instant::parse),
        Duration::class to codec(Duration::toIsoString, Duration::parseIsoString),
        JavaLocalDate::class to codec(JavaLocalDate::toString, JavaLocalDate::parse),
        JavaLocalDateTime::class to codec(JavaLocalDateTime::toString, JavaLocalDateTime::parse),
        JavaLocalTime::class to codec(JavaLocalTime::toString, JavaLocalTime::parse),
        JavaInstant::class to codec(JavaInstant::toString, JavaInstant::parse),
        OffsetDateTime::class to codec(OffsetDateTime::toString, OffsetDateTime::parse),
        JavaDuration::class to codec(JavaDuration::toString, JavaDuration::parse)
    )

    /**
     * Returns a codec that writes the constants of [enumClass] by name. The ordinal is a position in a
     * source file and would silently repoint an outstanding cursor when a constant is inserted in the
     * middle.
     */
    private fun enumCodec(enumClass: KClass<*>): SortCursorValueCodec<Enum<*>> {
        val byName = enumClass.java.enumConstants.filterIsInstance<Enum<*>>().associateBy(Enum<*>::name)

        return codec(Enum<*>::name) { name ->
            byName[name] ?: throw IllegalArgumentException("'$name' is not a constant of ${enumClass.simpleName}.")
        }
    }

    private fun <V : Any> codec(onEncode: (V) -> String, onDecode: (String) -> V): SortCursorValueCodec<V> =
        object : SortCursorValueCodec<V> {
            override fun encode(value: V): String = onEncode(value)
            override fun decode(raw: String): V = onDecode(raw)
        }

    private fun toStrictBoolean(raw: String): Boolean = when (raw) {
        "true" -> true
        "false" -> false
        else -> throw IllegalArgumentException("'$raw' is not 'true' or 'false'.")
    }
}
