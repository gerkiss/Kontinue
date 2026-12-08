package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.NullSortOrder
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.jdbc.selectAll
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private object IndexBooks : Table("index_books") {
    val id = long("id")
    val title = varchar("title", 40)
    val note = varchar("note", 40).nullable()
}

private object IndexAuthors : Table("index_authors") {
    val id = long("id")
}

class CaseTest {

    private val postgreSql = Engine.POSTGRESQL.dialect()

    // region index

    @Test
    fun `given an ascending order, when the index is created, then it lists the columns ascending`() {
        val case = case(sort = listOf(asc(IndexBooks.title)), tieBreaker = listOf(asc(IndexBooks.id)))

        val statement = case.createIndex(postgreSql)

        assertEquals("CREATE INDEX idx_index_books ON index_books (title, id)", statement)
    }

    @Test
    fun `given a descending order, when the index is created, then it lists the columns descending`() {
        val case = case(sort = listOf(desc(IndexBooks.title)), tieBreaker = listOf(desc(IndexBooks.id)))

        val statement = case.createIndex(postgreSql)

        assertEquals("CREATE INDEX idx_index_books ON index_books (title DESC, id DESC)", statement)
    }

    @Test
    fun `given a descending order that ends ascending, when the index is created, then only the first column is descending`() {
        val case = case(sort = listOf(desc(IndexBooks.title)), tieBreaker = listOf(asc(IndexBooks.id)))

        val statement = case.createIndex(postgreSql)

        assertEquals("CREATE INDEX idx_index_books ON index_books (title DESC, id)", statement)
    }

    @Test
    fun `given an index declared apart from the order, when the index is created, then it lists the declared columns`() {
        val case = case(
            sort = listOf(desc(IndexBooks.title)),
            tieBreaker = listOf(desc(IndexBooks.id)),
            index = listOf(asc(IndexBooks.title), asc(IndexBooks.id))
        )

        val statement = case.createIndex(postgreSql)

        assertEquals("CREATE INDEX idx_index_books ON index_books (title, id)", statement)
    }

    @Test
    fun `given a nullable column ascending and NULLS_FIRST, when the index is created, then it places the nulls first`() {
        val case = case(
            sort = listOf(asc(IndexBooks.note)),
            tieBreaker = listOf(asc(IndexBooks.id)),
            nullSortOrder = NullSortOrder.NULLS_FIRST
        )

        val statement = case.createIndex(postgreSql)

        assertEquals("CREATE INDEX idx_index_books ON index_books (note NULLS FIRST, id)", statement)
    }

    @Test
    fun `given a nullable column descending and NULLS_LAST, when the index is created, then it places the nulls last`() {
        val case = case(
            sort = listOf(desc(IndexBooks.note)),
            tieBreaker = listOf(desc(IndexBooks.id)),
            nullSortOrder = NullSortOrder.NULLS_LAST
        )

        val statement = case.createIndex(postgreSql)

        assertEquals("CREATE INDEX idx_index_books ON index_books (note DESC NULLS LAST, id DESC)", statement)
    }

    @Test
    fun `given a nullable column on MySQL, when the index is created, then it leaves the null placement out`() {
        val case = case(
            sort = listOf(asc(IndexBooks.note)),
            tieBreaker = listOf(asc(IndexBooks.id)),
            nullSortOrder = NullSortOrder.NULLS_FIRST
        )

        val statement = case.createIndex(Engine.MYSQL.dialect())

        assertEquals("CREATE INDEX idx_index_books ON index_books (note, id)", statement)
    }

    // endregion

    // region invalid cases

    @Test
    fun `given a nullable column without a null sort order, when the case is declared, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            case(sort = listOf(asc(IndexBooks.note)), tieBreaker = listOf(asc(IndexBooks.id)))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "Sorted books")
        assertContains(message, "index_books.note")
    }

    @Test
    fun `given an index over two tables, when the case is declared, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            case(sort = listOf(asc(IndexBooks.title)), tieBreaker = listOf(asc(IndexAuthors.id)))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "Sorted books")
        assertContains(message, "index_books")
        assertContains(message, "index_authors")
    }

    // endregion

    private fun case(
        sort: List<OrderKey>,
        tieBreaker: List<OrderKey>,
        nullSortOrder: NullSortOrder? = null,
        index: List<OrderKey> = sort + tieBreaker
    ): Case = Case(
        title = "Sorted books",
        query = { IndexBooks.selectAll() },
        sort = sort,
        tieBreaker = tieBreaker,
        nullSortOrder = nullSortOrder,
        index = index,
        depths = pages(100)
    )
}
