package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Turns a value into something no built-in codec would produce, so a lost codec is visible. */
private object ShoutingCodec : SortCursorValueCodec<String> {
    override fun encode(value: String): String = value.uppercase()
    override fun decode(raw: String): String = raw.lowercase()
}

private object RegistryBooks : Table("registry_books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val code = varchar("code", 20)

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
        field(code, valueCodec = ShoutingCodec)
    }
}

private object RegistryTags : Table("registry_tags") {
    val bookId = integer("book_id")
    val label = varchar("label", 50)
}

private val OtherBooks = RegistryBooks.alias("other_books")
private val OtherTags = RegistryTags.alias("other_tags")

/**
 * Which registries a query pages by, and what an alias contributes.
 *
 * An alias has to stay a side of its own: both halves of a self-join carry the same column names,
 * and only the alias tells `registry_books.id` from `other_books.id` — in an ORDER BY and in a
 * cursor alike.
 */
class QueryRegistriesTest {

    // region sides

    @Test
    fun `given a single table, when its sides are taken, then that table is the only one`() {
        val sides = withDatabaseContext { RegistryBooks.selectAll().sides() }

        assertEquals(listOf(RegistryBooks), sides)
    }

    @Test
    fun `given a join with an unregistered table, when sides are taken, then both tables are sides in join order`() {
        val sides = withDatabaseContext { booksWithTags().sides() }

        assertEquals(listOf(RegistryBooks, RegistryTags), sides)
    }

    @Test
    fun `given a self-join, when sides are taken, then the alias and the table it aliases are separate sides`() {
        val sides = withDatabaseContext { bookPairs().sides() }

        assertEquals(listOf(RegistryBooks, OtherBooks), sides)
    }

    // endregion

    // region registry discovery

    @Test
    fun `given a table that declares a registry, when looked up, then its own registry is returned`() {
        assertEquals(RegistryBooks.registry, RegistryBooks.sortFieldRegistryOrNull())
    }

    @Test
    fun `given a table that declares no registry, when looked up, then null is returned`() {
        assertNull(RegistryTags.sortFieldRegistryOrNull())
    }

    @Test
    fun `given an alias of a table that declares no registry, when looked up, then null is returned`() {
        assertNull(OtherTags.sortFieldRegistryOrNull())
    }

    @Test
    fun `given a join with an unregistered table, when registries are collected, then only the registered table contributes`() {
        val registries = withDatabaseContext { booksWithTags().sortFieldRegistries() }

        assertEquals(listOf(RegistryBooks.registry), registries)
    }

    @Test
    fun `given a self-join, when registries are collected, then both sides contribute a registry`() {
        val registries = withDatabaseContext { bookPairs().sortFieldRegistries() }

        val fields = registries[1].fields.map { it.qualifiedName }
        assertEquals(2, registries.size)
        assertEquals(RegistryBooks.registry, registries[0])
        assertEquals(listOf("other_books.title", "other_books.code", "other_books.id"), fields)
    }

    // endregion

    // region rebasing onto an alias

    @Test
    fun `given an alias, when its registry is looked up, then every field name carries the alias`() {
        val rebased = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        val fields = rebased.fields.map { it.qualifiedName }
        assertEquals(listOf("other_books.title", "other_books.code", "other_books.id"), fields)
    }

    @Test
    fun `given an alias, when its registry is looked up, then each field points at a column of the alias`() {
        val rebased = assertNotNull(OtherBooks.sortFieldRegistryOrNull())
        val title = assertNotNull(rebased.lookupField("other_books.title"))

        val column = title.reference.exposedColumnReference().column

        assertEquals("other_books", column.table.tableName)
        assertEquals("title", column.name)
        assertEquals(RegistryBooks.title.columnType, column.columnType)
    }

    @Test
    fun `given an alias, when its registry is looked up, then the tie-breaker carries the alias`() {
        val rebased = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        val tieBreaker = rebased.tieBreaker.map { it.name }
        assertEquals(listOf("other_books.id"), tieBreaker)
    }

    /**
     * The rebased field keeps the codec it was declared with rather than deriving one from the
     * column type, so an alias encodes and decodes cursor values exactly like the side it copies.
     */
    @Test
    fun `given a field declared with a custom value codec, when its registry is rebased onto an alias, then the value codec is carried over`() {
        val rebased = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        @Suppress("UNCHECKED_CAST")
        val code = assertNotNull(rebased.lookupField("other_books.code")) as SortField<String>

        assertEquals("QUIET", code.encodeValue("quiet"))
        assertEquals("quiet", code.decodeValue("QUIET"))
    }

    // endregion

    private fun booksWithTags() =
        RegistryBooks.join(RegistryTags, JoinType.INNER, RegistryBooks.id, RegistryTags.bookId).selectAll()

    private fun bookPairs() =
        RegistryBooks.join(OtherBooks, JoinType.INNER, RegistryBooks.id, OtherBooks[RegistryBooks.id]).selectAll()
}
