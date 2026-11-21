package io.github.gerkiss.kontinue.exposed.codec

import io.github.gerkiss.kontinue.core.InvalidCursorException
import io.github.gerkiss.kontinue.exposed.helpers.ColumnTypeMatrixTable
import io.github.gerkiss.kontinue.exposed.helpers.assertAll
import io.github.gerkiss.kontinue.exposed.helpers.columnTypeMatrixCases
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import io.github.gerkiss.kontinue.exposed.helpers.withMysqlModeDatabaseContext
import io.github.gerkiss.kontinue.exposed.sortField
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * What the codec shipped for each supported column type writes into a cursor, and what it refuses
 * to read back out of one.
 *
 * Every column type is covered in one go, from [columnTypeMatrixCases], rather than one type per
 * test, because the encoding is a single mechanism. [assertAll] reports every failing type together
 * instead of stopping at the first.
 *
 * Which codec a given column is handed in the first place is
 * [SortCursorValueCodecResolutionTest]'s subject.
 */
class BuiltInSortCursorValueCodecsTest {

    // region cursor text

    /**
     * Runs outside a transaction on purpose. Encoding must not need an open one, which it would if
     * it went through `valueToDB` and the thread local that reads.
     */
    @Test
    fun `given a value of any supported column type, when encoded and decoded, then the value comes back`() {
        columnTypeMatrixCases.assertAll { it.assertRoundTrips() }
    }

    @Test
    fun `given a value of any supported column type, when encoded, then the cursor text is the documented one`() {
        columnTypeMatrixCases.assertAll { it.assertEncodesToExpectedText() }
    }

    @Test
    fun `given a null value of any supported column type, when encoded and decoded, then null is preserved`() {
        columnTypeMatrixCases.assertAll { it.assertNullRoundTrips() }
    }

    // endregion

    // region dialect independence

    /**
     * Cursor text is handed to a client and comes back later, possibly to a different node. Making
     * it depend on `currentDialect` means a token is only as portable as the deployment that
     * issued it.
     */
    @Test
    fun `given the same value on two different dialects, when encoded, then the cursor text is identical`() {
        val onH2 = withDatabaseContext { columnTypeMatrixCases.map { it.label to it.encode() } }
        val onMysqlMode = withMysqlModeDatabaseContext { columnTypeMatrixCases.map { it.label to it.encode() } }

        val differing = onH2.zip(onMysqlMode)
            .filter { (h2, mysql) -> h2.second != mysql.second }
            .map { (h2, mysql) -> "  - ${h2.first}: H2 encoded '${h2.second}', MySQL mode encoded '${mysql.second}'" }

        assertTrue(differing.isEmpty(), "Cursor text is dialect dependent:\n${differing.joinToString("\n")}")
    }

    /**
     * The MySQL-mode UUID case on its own, because its failure mode is the quiet one: no exception,
     * just an array's identity hash written into the cursor and a wrong page handed back.
     */
    @Test
    fun `given a uuid value on MySQL mode, when encoded, then the cursor text is hex-and-dash rather than an array identity`() {
        val encoded = withMysqlModeDatabaseContext {
            columnTypeMatrixCases.first { it.columnName == "uuid_value" }.encode()
        }

        assertEquals("a4d5a4b1-2c3d-4e5f-8a9b-0c1d2e3f4a5b", encoded)
    }

    // endregion

    // region malformed cursor text

    @Test
    fun `given text that is not a number, when decoded for a numeric column, then InvalidCursorException is thrown`() {
        val exception = assertFailsWith<InvalidCursorException> {
            sortField(ColumnTypeMatrixTable.intValue).decodeValue("not-a-number")
        }

        assertContains(exception.message.orEmpty(), "column_type_matrix_table.int_value")
    }

    @Test
    fun `given a number wider than the column, when decoded for a byte column, then InvalidCursorException is thrown`() {
        val exception = assertFailsWith<InvalidCursorException> {
            sortField(ColumnTypeMatrixTable.byteValue).decodeValue("999")
        }

        val message = exception.message.orEmpty()
        assertContains(message, "column_type_matrix_table.byte_value")
        assertContains(message, "999")
    }

    /**
     * Kotlin's `String.toBoolean` maps everything that is not "true" to false, which would turn a
     * corrupt cursor into a valid-looking query over the wrong half of the table.
     */
    @Test
    fun `given text that is neither true nor false, when decoded for a boolean column, then InvalidCursorException is thrown`() {
        val exception = assertFailsWith<InvalidCursorException> {
            sortField(ColumnTypeMatrixTable.boolValue).decodeValue("yes")
        }

        val message = exception.message.orEmpty()
        assertContains(message, "column_type_matrix_table.bool_value")
        assertContains(message, "yes")
    }

    @Test
    fun `given a name that is not an enum constant, when decoded for an enum column, then InvalidCursorException is thrown`() {
        val exception = assertFailsWith<InvalidCursorException> {
            sortField(ColumnTypeMatrixTable.enumNameValue).decodeValue("URGENT")
        }

        val message = exception.message.orEmpty()
        assertContains(message, "column_type_matrix_table.enum_name_value")
        assertContains(message, "URGENT")
    }

    @Test
    fun `given text that is not a date, when decoded for a date column, then InvalidCursorException is thrown`() {
        val exception = assertFailsWith<InvalidCursorException> {
            sortField(ColumnTypeMatrixTable.kotlinDateValue).decodeValue("2026-13-45")
        }

        val message = exception.message.orEmpty()
        assertContains(message, "column_type_matrix_table.kotlin_date_value")
        assertContains(message, "2026-13-45")
    }

    @Test
    fun `given more than one character, when decoded for a char column, then InvalidCursorException is thrown`() {
        val exception = assertFailsWith<InvalidCursorException> {
            sortField(ColumnTypeMatrixTable.charValue).decodeValue("ab")
        }

        val message = exception.message.orEmpty()
        assertContains(message, "column_type_matrix_table.char_value")
        assertContains(message, "ab")
    }

    // endregion

    // region coverage

    /**
     * A column added to [ColumnTypeMatrixTable] without a case added next to it would otherwise be
     * declared and never exercised, which is exactly the gap these tests exist to close. Compared
     * by name rather than by count, so two cases for one column cannot cover for a column with none.
     */
    @Test
    fun `given the column type matrix table, when its columns are listed, then each one has a case`() {
        val columns = ColumnTypeMatrixTable.columns.map { it.name }.toSet()
        val covered = columnTypeMatrixCases.map { it.columnName }.toSet()

        assertEquals(columns, covered, "ColumnTypeMatrixTable columns and columnTypeMatrixCases have drifted apart")
    }

    // endregion
}
