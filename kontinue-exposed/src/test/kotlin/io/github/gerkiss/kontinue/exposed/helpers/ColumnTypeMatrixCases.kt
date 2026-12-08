package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.exposed.sortField
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import org.jetbrains.exposed.v1.core.Column
import java.math.BigDecimal
import java.time.OffsetDateTime
import kotlin.test.assertEquals
import kotlin.test.fail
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

/**
 * A column, a value it can hold, and the exact text that value has to become inside a cursor.
 *
 * The expected text is spelled out rather than derived, because it is a wire format: a cursor
 * handed out by one version of this library has to stay readable by the next one, and a test that
 * recomputes the encoding would happily follow it wherever it drifted.
 */
class ColumnTypeCase<T : Comparable<T>>(
    private val column: Column<T>,
    private val value: T,
    private val encoded: String
) {
    val columnName: String get() = column.name
    val label: String get() = "${column.name} (${column.columnType::class.simpleName})"

    private val field: SortField<T> = sortField(column)

    fun encode(): String? = field.encodeValue(value)

    fun assertEncodesToExpectedText() {
        assertEquals(encoded, encode(), "$label encoded to unexpected cursor text")
    }

    fun assertRoundTrips() {
        val roundTripped = field.decodeValue(field.encodeValue(value))
        assertEquals(value, roundTripped, "$label did not round-trip")
    }

    fun assertNullRoundTrips() {
        assertEquals(null, field.encodeValue(null), "$label encoded null to a non-null string")
        assertEquals(null, field.decodeValue(null), "$label decoded null to a non-null value")
    }
}

private fun <T : Comparable<T>> case(column: Column<T>, value: T, encoded: String) =
    ColumnTypeCase(column, value, encoded)

/**
 * Every supported column type, with a value chosen to be awkward: the extreme of its range, a
 * scale that a naive conversion would drop, a fractional second, a non-ASCII character.
 */
@OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
val columnTypeMatrixCases: List<ColumnTypeCase<*>> = listOf(

    // Whole numbers, each at the edge of its range, where a conversion through a narrower type or a
    // signed reading of an unsigned value would change the digits.
    case(
        column = ColumnTypeMatrixTable.byteValue,
        value = Byte.MIN_VALUE,
        encoded = "-128"
    ),
    case(
        column = ColumnTypeMatrixTable.ubyteValue,
        value = UByte.MAX_VALUE,
        encoded = "255"
    ),
    case(
        column = ColumnTypeMatrixTable.shortValue,
        value = Short.MIN_VALUE,
        encoded = "-32768"
    ),
    case(
        column = ColumnTypeMatrixTable.ushortValue,
        value = UShort.MAX_VALUE,
        encoded = "65535"
    ),
    case(
        column = ColumnTypeMatrixTable.intValue,
        value = Int.MIN_VALUE,
        encoded = "-2147483648"
    ),
    case(
        column = ColumnTypeMatrixTable.uintValue,
        value = UInt.MAX_VALUE,
        encoded = "4294967295"
    ),
    case(
        column = ColumnTypeMatrixTable.longValue,
        value = Long.MIN_VALUE,
        encoded = "-9223372036854775808"
    ),
    case(
        column = ColumnTypeMatrixTable.ulongValue,
        value = ULong.MAX_VALUE,
        encoded = "18446744073709551615"
    ),

    // Fractional numbers at values that are not round, where a shorter rendering still reads as the
    // same number but decodes to different bits, and where a decimal's scale has to survive because
    // BigDecimal equality is scale sensitive.
    case(
        column = ColumnTypeMatrixTable.floatValue,
        value = 0.1f + 0.2f,
        encoded = "0.3"
    ),
    case(
        column = ColumnTypeMatrixTable.doubleValue,
        value = 0.1 + 0.2,
        encoded = "0.30000000000000004"
    ),
    case(
        column = ColumnTypeMatrixTable.decimalValue,
        value = BigDecimal("11.50"),
        encoded = "11.50"
    ),

    // Text, which travels verbatim: a non-ASCII character, quotes, a backslash and a newline are
    // not escaped, a fixed-width column is not padded, and the empty string stays a string.
    case(
        column = ColumnTypeMatrixTable.charValue,
        value = 'ő',
        encoded = "ő"
    ),
    case(
        column = ColumnTypeMatrixTable.varcharValue,
        value = "árvíztűrő, \"quoted\" \\ and \n newline",
        encoded = "árvíztűrő, \"quoted\" \\ and \n newline"
    ),
    case(
        column = ColumnTypeMatrixTable.fixedCharValue,
        value = "padded",
        encoded = "padded"
    ),
    case(
        column = ColumnTypeMatrixTable.textValue,
        value = "",
        encoded = ""
    ),

    // Booleans as the two words, rather than whatever number the dialect stores them as.
    case(
        column = ColumnTypeMatrixTable.boolValue,
        value = false,
        encoded = "false"
    ),

    // UUIDs as hex and dash, in both flavours. On MySQL, MariaDB and SQLite the driver is handed a
    // 16-byte array, whose own text form is an identity hash rather than the value.
    case(
        column = ColumnTypeMatrixTable.uuidValue,
        value = Uuid.parse("a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"),
        encoded = "a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"
    ),
    case(
        column = ColumnTypeMatrixTable.javaUuidValue,
        value = JavaUUID.fromString("a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"),
        encoded = "a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b"
    ),

    // Enums by name for both storage strategies, so that inserting a constant in the middle of the
    // enum does not repoint cursors that are already out there.
    case(
        column = ColumnTypeMatrixTable.enumOrdinalValue,
        value = Priority.HIGH,
        encoded = "HIGH"
    ),
    case(
        column = ColumnTypeMatrixTable.enumNameValue,
        value = Priority.HIGH,
        encoded = "HIGH"
    ),

    // The kotlinx-datetime family as ISO-8601, carrying nanoseconds and a written offset, so that
    // neither precision nor the offset is left to the JVM's own zone on the way back.
    case(
        column = ColumnTypeMatrixTable.kotlinDateValue,
        value = LocalDate(2026, 8, 24),
        encoded = "2026-08-24"
    ),
    case(
        column = ColumnTypeMatrixTable.kotlinDatetimeValue,
        value = LocalDateTime(2026, 8, 24, 10, 15, 30, 123456789),
        encoded = "2026-08-24T10:15:30.123456789"
    ),
    case(
        column = ColumnTypeMatrixTable.kotlinTimeValue,
        value = LocalTime(10, 15, 30, 123456789),
        encoded = "10:15:30.123456789"
    ),
    case(
        column = ColumnTypeMatrixTable.kotlinTimestampValue,
        value = Instant.parse("2026-08-24T10:15:30.123456789Z"),
        encoded = "2026-08-24T10:15:30.123456789Z"
    ),
    case(
        column = ColumnTypeMatrixTable.kotlinOffsetValue,
        value = OffsetDateTime.parse("2026-08-24T10:15:30.123456789+02:00"),
        encoded = "2026-08-24T10:15:30.123456789+02:00"
    ),
    case(
        column = ColumnTypeMatrixTable.kotlinDurationValue,
        value = 90.minutes,
        encoded = "PT1H30M"
    ),

    // The java.time family, the same values through the other set of column types, which is what
    // shows that the codecs are keyed on the shared bases rather than on one library's classes.
    case(
        column = ColumnTypeMatrixTable.javaDateValue,
        value = JavaLocalDate.of(2026, 8, 24),
        encoded = "2026-08-24"
    ),
    case(
        column = ColumnTypeMatrixTable.javaDatetimeValue,
        value = JavaLocalDateTime.of(2026, 8, 24, 10, 15, 30, 123456789),
        encoded = "2026-08-24T10:15:30.123456789"
    ),
    case(
        column = ColumnTypeMatrixTable.javaTimeValue,
        value = JavaLocalTime.of(10, 15, 30, 123456789),
        encoded = "10:15:30.123456789"
    ),
    case(
        column = ColumnTypeMatrixTable.javaTimestampValue,
        value = JavaInstant.parse("2026-08-24T10:15:30.123456789Z"),
        encoded = "2026-08-24T10:15:30.123456789Z"
    ),
    case(
        column = ColumnTypeMatrixTable.javaOffsetValue,
        value = OffsetDateTime.parse("2026-08-24T10:15:30.123456789+02:00"),
        encoded = "2026-08-24T10:15:30.123456789+02:00"
    ),
    case(
        column = ColumnTypeMatrixTable.javaDurationValue,
        value = JavaDuration.ofMinutes(90),
        encoded = "PT1H30M"
    )
)

/**
 * Runs [check] against every case and reports all failures together.
 *
 * One assertion per case would stop at the first broken type and hide the rest, which is how a
 * type matrix ends up being fixed one release at a time.
 */
fun List<ColumnTypeCase<*>>.assertAll(check: (ColumnTypeCase<*>) -> Unit) {
    val failures = mapNotNull { case ->
        runCatching { check(case) }.exceptionOrNull()?.let { "  - ${it.message ?: it}" }
    }

    if (failures.isNotEmpty()) {
        fail("${failures.size} of $size column types failed:\n${failures.joinToString("\n")}")
    }
}
