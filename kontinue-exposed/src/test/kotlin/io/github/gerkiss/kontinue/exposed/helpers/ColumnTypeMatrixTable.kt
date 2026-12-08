package io.github.gerkiss.kontinue.exposed.helpers

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.java.javaUUID
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import org.jetbrains.exposed.v1.datetime.date as kotlinDate
import org.jetbrains.exposed.v1.datetime.datetime as kotlinDatetime
import org.jetbrains.exposed.v1.datetime.duration as kotlinDuration
import org.jetbrains.exposed.v1.datetime.time as kotlinTime
import org.jetbrains.exposed.v1.datetime.timestamp as kotlinTimestamp
import org.jetbrains.exposed.v1.datetime.timestampWithTimeZone as kotlinTimestampWithTimeZone
import org.jetbrains.exposed.v1.javatime.date as javaDate
import org.jetbrains.exposed.v1.javatime.datetime as javaDatetime
import org.jetbrains.exposed.v1.javatime.duration as javaDuration
import org.jetbrains.exposed.v1.javatime.time as javaTime
import org.jetbrains.exposed.v1.javatime.timestamp as javaTimestamp
import org.jetbrains.exposed.v1.javatime.timestampWithTimeZone as javaTimestampWithTimeZone

enum class Priority { LOW, NORMAL, HIGH }

/**
 * One column per column type this library claims to support as a sort field.
 *
 * The date and time columns are declared twice, once from `exposed-kotlin-datetime` and once from
 * `exposed-java-time`, because the codecs are keyed on the abstract bases in `exposed-core` that
 * both families extend. Two rows here are what turns that claim into a checked one.
 *
 * A column added here needs a [ColumnTypeCase] next to it in [columnTypeMatrixCases], which
 * [BuiltInSortCursorValueCodecsTest] checks rather than trusts.
 */
@OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
object ColumnTypeMatrixTable : Table("column_type_matrix_table") {
    val byteValue = byte("byte_value")
    val ubyteValue = ubyte("ubyte_value")
    val shortValue = short("short_value")
    val ushortValue = ushort("ushort_value")
    val intValue = integer("int_value")
    val uintValue = uinteger("uint_value")
    val longValue = long("long_value")
    val ulongValue = ulong("ulong_value")
    val floatValue = float("float_value")
    val doubleValue = double("double_value")
    val decimalValue = decimal("decimal_value", 10, 2)
    val charValue = char("char_value")
    val varcharValue = varchar("varchar_value", 64)
    val fixedCharValue = char("fixed_char_value", 8)
    val textValue = text("text_value")
    val boolValue = bool("bool_value")
    val uuidValue = uuid("uuid_value")
    val javaUuidValue = javaUUID("java_uuid_value")
    val enumOrdinalValue = enumeration<Priority>("enum_ordinal_value")
    val enumNameValue = enumerationByName<Priority>("enum_name_value", 16)

    val kotlinDateValue = kotlinDate("kotlin_date_value")
    val kotlinDatetimeValue = kotlinDatetime("kotlin_datetime_value")
    val kotlinTimeValue = kotlinTime("kotlin_time_value")
    val kotlinTimestampValue = kotlinTimestamp("kotlin_timestamp_value")
    val kotlinOffsetValue = kotlinTimestampWithTimeZone("kotlin_offset_value")
    val kotlinDurationValue = kotlinDuration("kotlin_duration_value")

    val javaDateValue = javaDate("java_date_value")
    val javaDatetimeValue = javaDatetime("java_datetime_value")
    val javaTimeValue = javaTime("java_time_value")
    val javaTimestampValue = javaTimestamp("java_timestamp_value")
    val javaOffsetValue = javaTimestampWithTimeZone("java_offset_value")
    val javaDurationValue = javaDuration("java_duration_value")
}
