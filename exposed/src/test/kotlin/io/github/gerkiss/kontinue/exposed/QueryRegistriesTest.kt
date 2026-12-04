package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.TieBreakerField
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
        field(code, name = "isbn", valueCodec = ShoutingCodec)
        tieBreaker(id, SortDirection.DESC)
    }
}

private object RegistryTags : Table("registry_tags") {
    val bookId = integer("book_id")
    val label = varchar("label", 50)
}

private val OtherBooks = RegistryBooks.alias("other_books")
private val OtherTags = RegistryTags.alias("other_tags")

/**
 * Which registries a query pages by, what an alias contributes, and which fields are nullable in a
 * query whose rows can lack a table.
 *
 * An alias has to stay a side of its own: both halves of a self-join carry the same column names,
 * and only the alias tells `registry_books.id` from `other_books.id` — in an ORDER BY and in a
 * cursor alike.
 */
class QueryRegistriesTest {

    // region taking a query's sides

    @Test
    fun `given a single table, when its sides are taken, then that table is the only one`() {
        val sides = withDatabaseContext { RegistryBooks.selectAll().sides() }

        assertEquals(listOf(RegistryBooks), sides)
    }

    @Test
    fun `given an INNER join of two tables, when its sides are taken, then both tables are sides in join order`() {
        val sides = withDatabaseContext { booksWithTags().sides() }

        assertEquals(listOf(RegistryBooks, RegistryTags), sides)
    }

    @Test
    fun `given a self-join, when its sides are taken, then the alias and the table it aliases are separate sides`() {
        val sides = withDatabaseContext { bookPairs().sides() }

        assertEquals(listOf(RegistryBooks, OtherBooks), sides)
    }

    @Test
    fun `given a join to a subquery, when its sides are taken, then the subquery's table under its alias is a side`() {
        val sides = withDatabaseContext { booksWithBookRows().sides() }

        assertEquals(listOf(RegistryBooks, RegistryBooks.alias("book_rows")), sides)
    }

    // endregion

    // region looking up a registry

    @Test
    fun `given a table that declares a registry, when its registry is looked up, then that registry is returned`() {
        assertEquals(RegistryBooks.registry, RegistryBooks.sortFieldRegistryOrNull())
    }

    @Test
    fun `given a table that declares no registry, when its registry is looked up, then null is returned`() {
        assertNull(RegistryTags.sortFieldRegistryOrNull())
    }

    // endregion

    // region looking up an alias's registry

    @Test
    fun `given an alias of a table that declares no registry, when its registry is looked up, then null is returned`() {
        assertNull(OtherTags.sortFieldRegistryOrNull())
    }

    @Test
    fun `given an alias, when its registry is looked up, then every field name carries the alias`() {
        val registry = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        val fields = registry.fields.map { it.qualifiedName }
        assertEquals(listOf("other_books.title", "other_books.isbn", "other_books.id"), fields)
    }

    @Test
    fun `given an alias, when its registry is looked up, then a field points at its column in the alias`() {
        val registry = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        val title = assertNotNull(registry.lookupField("other_books.title"))
        val column = title.reference.exposedColumnReference().column
        assertEquals("other_books", column.table.tableName)
        assertEquals("title", column.name)
        assertEquals(RegistryBooks.title.columnType, column.columnType)
    }

    @Test
    fun `given an alias of a table with a field declared under a name of its own, when its registry is looked up, then that field points at its column in the alias`() {
        val registry = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        val isbn = assertNotNull(registry.lookupField("other_books.isbn"))
        val column = isbn.reference.exposedColumnReference().column
        assertEquals("other_books", column.table.tableName)
        assertEquals("code", column.name)
        assertEquals(RegistryBooks.code.columnType, column.columnType)
    }

    @Test
    fun `given an alias, when its registry is looked up, then the tie-breaker carries the alias and keeps its direction`() {
        val registry = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        assertEquals(listOf(TieBreakerField("other_books.id", SortDirection.DESC)), registry.tieBreaker)
    }

    @Test
    fun `given an alias of a table with a field declared with a custom value codec, when its registry is looked up, then that field keeps the value codec`() {
        val registry = assertNotNull(OtherBooks.sortFieldRegistryOrNull())

        @Suppress("UNCHECKED_CAST")
        val isbn = assertNotNull(registry.lookupField("other_books.isbn")) as SortField<String>
        assertEquals("QUIET", isbn.encodeValue("quiet"))
        assertEquals("quiet", isbn.decodeValue("QUIET"))
    }

    // endregion

    // region collecting a query's registries

    @Test
    fun `given a join with an unregistered table, when its registries are collected, then only the registered table contributes`() {
        val registries = withDatabaseContext { booksWithTags().sortFieldRegistries() }

        assertEquals(listOf(RegistryBooks.registry), registries)
    }

    @Test
    fun `given a self-join, when its registries are collected, then both sides contribute a registry`() {
        val registries = withDatabaseContext { bookPairs().sortFieldRegistries() }

        assertEquals(2, registries.size)
        assertEquals(RegistryBooks.registry, registries[0])
        val fields = registries[1].fields.map { it.qualifiedName }
        assertEquals(listOf("other_books.title", "other_books.isbn", "other_books.id"), fields)
    }

    @Test
    fun `given a join to a subquery, when its registries are collected, then the subquery contributes one named after its alias`() {
        val registries = withDatabaseContext { booksWithBookRows().sortFieldRegistries() }

        assertEquals(2, registries.size)
        val fields = registries[1].fields.map { it.qualifiedName }
        assertEquals(listOf("book_rows.title", "book_rows.isbn", "book_rows.id"), fields)
    }

    // endregion

    // region making fields nullable in the tables a row can lack

    @Test
    fun `given the alias among the tables, when fields are made nullable in them, then only the alias's fields are nullable`() {
        val registries = bookAndOtherBookRegistries().withNullableFieldsIn(setOf(OtherBooks))

        val nullable = registries.flatMap { it.fields }.filter { it.reference.isNullable }.map { it.qualifiedName }
        assertEquals(listOf("other_books.title", "other_books.isbn", "other_books.id"), nullable)
    }

    @Test
    fun `given no tables, when fields are made nullable in them, then no field is nullable`() {
        val registries = bookAndOtherBookRegistries().withNullableFieldsIn(emptySet())

        val nullable = registries.flatMap { it.fields }.filter { it.reference.isNullable }.map { it.qualifiedName }
        assertEquals(emptyList(), nullable)
    }

    @Test
    fun `given a registry mixing the table's and the alias's fields and the alias among the tables, when fields are made nullable in them, then only the alias's fields are nullable`() {
        val mixed = SortFieldRegistry(fields = bookAndOtherBookRegistries().flatMap { it.fields })

        val registries = listOf(mixed).withNullableFieldsIn(setOf(OtherBooks))

        val nullable = registries.single().fields.filter { it.reference.isNullable }.map { it.qualifiedName }
        assertEquals(listOf("other_books.title", "other_books.isbn", "other_books.id"), nullable)
    }

    @Test
    fun `given the alias among the tables, when fields are made nullable in them, then no registry keeps a tie-breaker`() {
        val registries = bookAndOtherBookRegistries().withNullableFieldsIn(setOf(OtherBooks))

        val tieBreakers = registries.map { it.tieBreaker }
        assertEquals(listOf(emptyList(), emptyList()), tieBreakers)
    }

    // endregion

    private fun booksWithTags() =
        RegistryBooks.join(RegistryTags, JoinType.INNER, RegistryBooks.id, RegistryTags.bookId).selectAll()

    private fun bookPairs() =
        RegistryBooks.join(OtherBooks, JoinType.INNER, RegistryBooks.id, OtherBooks[RegistryBooks.id]).selectAll()

    private fun booksWithBookRows() = RegistryBooks.selectAll().alias("book_rows").let { bookRows ->
        RegistryBooks.join(bookRows, JoinType.INNER, RegistryBooks.id, bookRows[RegistryBooks.id]).selectAll()
    }

    private fun bookAndOtherBookRegistries() =
        listOf(RegistryBooks.registry, assertNotNull(OtherBooks.sortFieldRegistryOrNull()))
}
