package io.github.gerkiss.kontinue.exposed.codec

import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.exposed.helpers.Priority
import io.github.gerkiss.kontinue.exposed.sortField
import io.github.gerkiss.kontinue.exposed.stubs.columnTypeStub
import io.github.gerkiss.kontinue.exposed.stubs.stub
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** An auto-increment entity id, the shape `IntIdTable` gives its primary key. */
private object EntityIdTable : IntIdTable("entity_id_table")

/** A wrapper around a stored value, the shape Exposed's `transform` produces. */
private data class Money(val cents: Long) : Comparable<Money> {
    override fun compareTo(other: Money): Int = cents.compareTo(other.cents)
}

private object WrapperTable : Table("wrapper_table") {
    val money = long("money").transform(unwrap = { it.cents }, wrap = { Money(it) })
}

/** Column types the built-in codec table has no branch for, and is not supposed to guess at. */
private object UnsupportedTable : Table("unsupported_table") {
    val opaque = stub("opaque", columnTypeStub<Int>())
    val custom = customEnumeration(
        name = "custom",
        sql = "VARCHAR(16)",
        fromDb = { Priority.valueOf(it as String) },
        toDb = { it.name }
    )
}

/**
 * Which codec a column ends up with, which is decided once, when the sort field is declared.
 *
 * Three answers are possible: the built-in one for the column type, a composed one for a column
 * type that wraps another, or the one the caller passed. A fourth case — none of the above — has
 * to be a failure rather than a guess, and this is where that is pinned down.
 *
 * What the codecs then write into a cursor is [BuiltInSortCursorValueCodecsTest]'s subject.
 */
class SortCursorValueCodecResolutionTest {

    // region wrapped column types

    /**
     * An `IntIdTable` primary key is an `EntityIDColumnType` around an `AutoIncColumnType` around
     * an `IntegerColumnType`. Nothing about the cursor changes because of those two layers.
     */
    @Test
    fun `given an auto-increment entity id column, when a value is encoded and decoded, then the underlying type's value codec is used`() {
        val field = sortField(EntityIdTable.id)

        assertEquals("42", field.encodeValue(42))
        assertEquals(42, field.decodeValue("42"))
    }

    /**
     * A transformed column stores something other than what it exposes, so its codec is composed
     * from the delegate's rather than substituted for it: the cursor carries the stored form, and
     * the wrapper is rebuilt on the way back.
     */
    @Test
    fun `given a transformed column, when a value is encoded and decoded, then the stored form travels in the cursor`() {
        val field = sortField(WrapperTable.money)

        assertEquals("1250", field.encodeValue(Money(1250)))
        assertEquals(Money(1250), field.decodeValue("1250"))
    }

    // endregion

    // region unsupported column types

    /**
     * An unsupported column type is reported while the registry is built, which for the usual
     * `object Table` declaration is at application start, rather than at the moment somebody's
     * cursor turns out to be undecodable.
     */
    @Test
    fun `given an unsupported column type, when a sort field is declared, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            sortField(UnsupportedTable.opaque)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "unsupported_table.opaque")
        assertContains(message, "ColumnTypeStub")
    }

    /**
     * `customEnumeration` is the realistic case: the column type keeps no reference to the enum
     * class, so the library cannot resolve the constants and has to ask.
     */
    @Test
    fun `given an unsupported column type from customEnumeration, when a sort field is declared, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            sortField(UnsupportedTable.custom)
        }

        assertContains(exception.message.orEmpty(), "unsupported_table.custom")
    }

    @Test
    fun `given an unsupported column type and a custom value codec, when a sort field is declared, then the column becomes sortable`() {
        val valueCodec = object : SortCursorValueCodec<Priority> {
            override fun encode(value: Priority): String = value.name
            override fun decode(raw: String): Priority = Priority.valueOf(raw)
        }

        val field = sortField(UnsupportedTable.custom, valueCodec = valueCodec)

        assertEquals("HIGH", field.encodeValue(Priority.HIGH))
        assertEquals(Priority.HIGH, field.decodeValue("HIGH"))
    }

    // endregion
}
