package io.github.gerkiss.kontinue.core

import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.reflect.KClass
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.minutes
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

private enum class ValueCodecPriority { LOW, HIGH }

private data class UnsupportedValue(val id: Int)

/**
 * A value class, a value of it, and the exact text that value has to become inside a cursor.
 *
 * The expected text is spelled out rather than derived, because it is a wire format: a cursor handed
 * out by one version of this library has to stay readable by the next one.
 */
private class ValueCodecCase<T : Any>(
    private val valueClass: KClass<T>,
    private val value: T,
    val encoded: String
) {
    val label: String get() = "${valueClass.simpleName} $value"

    private val valueCodec: SortCursorValueCodec<T> get() = checkNotNull(SortCursorValueCodecs.builtInFor(valueClass))

    fun encode(): String = valueCodec.encode(value)

    fun roundTripsUnchanged(): Boolean = valueCodec.decode(valueCodec.encode(value)) == value
}

@OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
private val valueCodecCases: List<ValueCodecCase<*>> = listOf(
    // Whole numbers, each at the edge of its range, where a conversion through a narrower type or a
    // signed reading of an unsigned value would change the digits.
    ValueCodecCase(Byte::class, Byte.MIN_VALUE, "-128"),
    ValueCodecCase(UByte::class, UByte.MAX_VALUE, "255"),
    ValueCodecCase(Short::class, Short.MIN_VALUE, "-32768"),
    ValueCodecCase(UShort::class, UShort.MAX_VALUE, "65535"),
    ValueCodecCase(Int::class, Int.MIN_VALUE, "-2147483648"),
    ValueCodecCase(UInt::class, UInt.MAX_VALUE, "4294967295"),
    ValueCodecCase(Long::class, Long.MIN_VALUE, "-9223372036854775808"),
    ValueCodecCase(ULong::class, ULong.MAX_VALUE, "18446744073709551615"),

    // Fractional numbers at values that are not round, where a shorter rendering still reads as the
    // same number but decodes to different bits, and where a decimal's scale has to survive because
    // BigDecimal equality is scale sensitive.
    ValueCodecCase(Float::class, 0.1f + 0.2f, "0.3"),
    ValueCodecCase(Double::class, 0.1 + 0.2, "0.30000000000000004"),
    ValueCodecCase(BigDecimal::class, BigDecimal("11.50"), "11.50"),

    // Text, which travels verbatim: a non-ASCII character, quotes, a backslash and a newline are not
    // escaped, and the empty string stays a string.
    ValueCodecCase(Char::class, 'ő', "ő"),
    ValueCodecCase(String::class, "árvíztűrő, \"quoted\" \\ and \n newline", "árvíztűrő, \"quoted\" \\ and \n newline"),
    ValueCodecCase(String::class, "", ""),

    ValueCodecCase(Boolean::class, false, "false"),

    ValueCodecCase(Uuid::class, Uuid.parse("a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"), "a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"),
    ValueCodecCase(JavaUUID::class, JavaUUID.fromString("a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"), "a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"),

    ValueCodecCase(ValueCodecPriority::class, ValueCodecPriority.HIGH, "HIGH"),

    // Dates and times as ISO-8601, carrying nanoseconds and a written offset.
    ValueCodecCase(KotlinLocalDate::class, KotlinLocalDate(2026, 8, 24), "2026-08-24"),
    ValueCodecCase(
        KotlinLocalDateTime::class,
        KotlinLocalDateTime(2026, 8, 24, 10, 15, 30, 123456789),
        "2026-08-24T10:15:30.123456789"
    ),
    ValueCodecCase(KotlinLocalTime::class, KotlinLocalTime(10, 15, 30, 123456789), "10:15:30.123456789"),
    ValueCodecCase(Instant::class, Instant.parse("2026-08-24T10:15:30.123456789Z"), "2026-08-24T10:15:30.123456789Z"),
    ValueCodecCase(kotlin.time.Duration::class, 90.minutes, "PT1H30M"),
    ValueCodecCase(JavaLocalDate::class, JavaLocalDate.of(2026, 8, 24), "2026-08-24"),
    ValueCodecCase(
        JavaLocalDateTime::class,
        JavaLocalDateTime.of(2026, 8, 24, 10, 15, 30, 123456789),
        "2026-08-24T10:15:30.123456789"
    ),
    ValueCodecCase(JavaLocalTime::class, JavaLocalTime.of(10, 15, 30, 123456789), "10:15:30.123456789"),
    ValueCodecCase(
        JavaInstant::class,
        JavaInstant.parse("2026-08-24T10:15:30.123456789Z"),
        "2026-08-24T10:15:30.123456789Z"
    ),
    ValueCodecCase(
        OffsetDateTime::class,
        OffsetDateTime.parse("2026-08-24T10:15:30.123456789+02:00"),
        "2026-08-24T10:15:30.123456789+02:00"
    ),
    ValueCodecCase(JavaDuration::class, JavaDuration.ofMinutes(90), "PT1H30M")
)

class SortCursorValueCodecsTest {

    // region cursor text

    @Test
    fun `given a value of any supported class, when encoded, then the cursor text is the documented one`() {
        val expected = valueCodecCases.map { it.label to it.encoded }

        val encoded = valueCodecCases.map { it.label to it.encode() }

        assertEquals(expected, encoded)
    }

    @Test
    fun `given a value of any supported class, when encoded and decoded, then the value comes back`() {
        val notRoundTripped = valueCodecCases.filterNot { it.roundTripsUnchanged() }.map { it.label }

        assertEquals(emptyList(), notRoundTripped)
    }

    // endregion

    // region lookup

    @Test
    fun `given a class with no built-in codec, when its codec is looked up, then there is none`() {
        val valueCodec = SortCursorValueCodecs.builtInFor(UnsupportedValue::class)

        assertNull(valueCodec)
    }

    @Test
    fun `given the boxed java class of a number, when its codec is looked up, then it is the codec of the kotlin class`() {
        val valueCodec = SortCursorValueCodecs.builtInFor(Int::class.javaObjectType.kotlin)

        val encoded = valueCodec?.encode(42)

        assertEquals("42", encoded)
    }

    // endregion

    // region malformed cursor text

    @Test
    fun `given a number wider than the class, when decoded as a byte, then NumberFormatException is thrown`() {
        val valueCodec = checkNotNull(SortCursorValueCodecs.builtInFor(Byte::class))

        val exception = assertFailsWith<NumberFormatException> { valueCodec.decode("999") }

        assertContains(exception.message.orEmpty(), "999")
    }

    @Test
    fun `given text that is neither true nor false, when decoded as a boolean, then IllegalArgumentException is thrown`() {
        val valueCodec = checkNotNull(SortCursorValueCodecs.builtInFor(Boolean::class))

        val exception = assertFailsWith<IllegalArgumentException> { valueCodec.decode("yes") }

        assertContains(exception.message.orEmpty(), "yes")
    }

    @Test
    fun `given a name that is not an enum constant, when decoded as the enum, then IllegalArgumentException is thrown`() {
        val valueCodec = checkNotNull(SortCursorValueCodecs.builtInFor(ValueCodecPriority::class))

        val exception = assertFailsWith<IllegalArgumentException> { valueCodec.decode("URGENT") }

        val message = exception.message.orEmpty()
        assertContains(message, "URGENT")
        assertContains(message, "ValueCodecPriority")
    }

    @Test
    fun `given more than one character, when decoded as a char, then IllegalArgumentException is thrown`() {
        val valueCodec = checkNotNull(SortCursorValueCodecs.builtInFor(Char::class))

        assertFailsWith<IllegalArgumentException> { valueCodec.decode("ab") }
    }

    @Test
    fun `given text that is not a date, when decoded as a kotlinx date, then IllegalArgumentException is thrown`() {
        val valueCodec = checkNotNull(SortCursorValueCodecs.builtInFor(KotlinLocalDate::class))

        val exception = assertFailsWith<IllegalArgumentException> { valueCodec.decode("2026-13-45") }

        assertContains(exception.message.orEmpty(), "2026-13-45")
    }

    // endregion
}
