package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.CompositeIdTable
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Tie-breaker is the generated id, nothing to declare. */
private object BuilderBooks : LongIdTable("builder_books"), SortableTable {
    val title = varchar("title", 255)
    val price = double("price").nullable()

    override val registry = sortFieldRegistry {
        field(title)
        field(price)
    }
}

/** Plain table with a single custom primary key. */
private object BuilderEvents : Table("builder_events"), SortableTable {
    val eventId = long("event_id")
    val name = varchar("name", 100)
    override val primaryKey = PrimaryKey(eventId)

    override val registry = sortFieldRegistry {
        field(name)
    }
}

/** Plain table with a composite primary key. */
private object BuilderBookTags : Table("builder_book_tags"), SortableTable {
    val bookId = long("book_id")
    val tagId = long("tag_id")
    val addedAt = long("added_at")
    override val primaryKey = PrimaryKey(bookId, tagId)

    override val registry = sortFieldRegistry {
        field(addedAt)
    }
}

/** The same composite key, but through EntityID columns. */
private object BuilderMemberships : CompositeIdTable("builder_memberships"), SortableTable {
    val orgId = long("org_id").entityId()
    val userId = long("user_id").entityId()
    val joinedAt = long("joined_at")
    override val primaryKey = PrimaryKey(orgId, userId)

    override val registry = sortFieldRegistry {
        field(joinedAt)
    }
}

/** No primary key, so the tie-breaker has to be named, and it can carry a direction. */
private object BuilderAuditLog : Table("builder_audit_log"), SortableTable {
    val occurredAt = long("occurred_at")
    val sequence = long("sequence")
    val actor = varchar("actor", 100)

    override val registry = sortFieldRegistry {
        field(actor)
        tieBreaker(occurredAt, SortDirection.DESC)
        tieBreaker(sequence, SortDirection.DESC)
    }
}

/** Renamed sort field, which the derived tie-breaker has to follow. */
private object BuilderRenamed : LongIdTable("builder_renamed"), SortableTable {
    val title = varchar("title", 255)

    override val registry = sortFieldRegistry {
        field(id, name = "book")
        field(title)
    }
}

/** Another table whose column names collide with the ones registered below. */
private object BuilderSibling : LongIdTable("builder_sibling") {
    val title = varchar("title", 255)
}

/**
 * A registry is not limited to its own table's columns, and column names repeat across tables.
 * Neither the duplicate check nor the key derivation may confuse a sibling's column with its own.
 */
private object BuilderShared : LongIdTable("builder_shared"), SortableTable {
    val title = varchar("title", 255)

    override val registry = sortFieldRegistry {
        field(title)
        field(BuilderSibling.title)
        field(BuilderSibling.id)
    }
}

/** Primary key that should not be the tie-breaker, so the declaration has to override it. */
private object BuilderSnapshots : LongIdTable("builder_snapshots"), SortableTable {
    val takenAt = long("taken_at")

    override val registry = sortFieldRegistry {
        field(id)
        tieBreaker(takenAt, SortDirection.DESC)
    }
}

/** Tie-breakers named rather than derived, and declared without a direction of their own. */
private object BuilderReceipts : LongIdTable("builder_receipts"), SortableTable {
    val issuedAt = long("issued_at")

    override val registry = sortFieldRegistry {
        tieBreaker(issuedAt)
        tieBreaker(id)
    }
}

class SortFieldRegistryBuilderTest {

    // region derived tie-breaker

    @Test
    fun `given a generated id, when the registry is built, then it is both the tie-breaker and a sortable field`() {
        val tieBreaker = BuilderBooks.registry.tieBreaker.map { it.name }
        val directions = BuilderBooks.registry.tieBreaker.map { it.direction }
        val fields = BuilderBooks.registry.fields.map { it.name }

        assertEquals(listOf("builder_books.id"), tieBreaker)
        assertEquals(listOf(null), directions)
        assertEquals(listOf("title", "price", "id"), fields)
    }

    @Test
    fun `given a custom single-column primary key, when the registry is built, then that key is the tie-breaker`() {
        val tieBreaker = BuilderEvents.registry.tieBreaker.map { it.name }

        assertEquals(listOf("builder_events.event_id"), tieBreaker)
    }

    @Test
    fun `given a composite primary key, when the registry is built, then the tie-breaker follows the key order`() {
        val tieBreaker = BuilderBookTags.registry.tieBreaker.map { it.name }

        assertEquals(listOf("builder_book_tags.book_id", "builder_book_tags.tag_id"), tieBreaker)
    }

    @Test
    fun `given a composite entity id, when the registry is built, then the tie-breaker follows the key order`() {
        val tieBreaker = BuilderMemberships.registry.tieBreaker.map { it.name }

        assertEquals(listOf("builder_memberships.org_id", "builder_memberships.user_id"), tieBreaker)
    }

    @Test
    fun `given a renamed primary key column, when the registry is built, then the tie-breaker uses the new name`() {
        val tieBreaker = BuilderRenamed.registry.tieBreaker.map { it.name }

        assertEquals(listOf("builder_renamed.book"), tieBreaker)
    }

    @Test
    fun `given another table's identically named key registered, when the registry is built, then the own key is the tie-breaker`() {
        val tieBreaker = BuilderShared.registry.tieBreaker.map { it.name }

        assertEquals(listOf("builder_shared.id"), tieBreaker)
    }

    // endregion

    // region declared tie-breaker

    @Test
    fun `given declared tie-breakers, when the registry is built, then their order and direction are kept`() {
        val tieBreaker = BuilderAuditLog.registry.tieBreaker.map { it.name }
        val directions = BuilderAuditLog.registry.tieBreaker.map { it.direction }

        assertEquals(listOf("builder_audit_log.occurred_at", "builder_audit_log.sequence"), tieBreaker)
        assertEquals(listOf(SortDirection.DESC, SortDirection.DESC), directions)
    }

    @Test
    fun `given a declared tie-breaker on a table with a primary key, when the registry is built, then the declaration wins`() {
        val tieBreaker = BuilderSnapshots.registry.tieBreaker.map { it.name }
        val fields = BuilderSnapshots.registry.fields.map { it.name }

        assertEquals(listOf("builder_snapshots.taken_at"), tieBreaker)
        assertEquals(listOf("id", "taken_at"), fields)
    }

    @Test
    fun `given tie-breakers declared without a direction, when the registry is built, then they carry none of their own`() {
        val tieBreaker = BuilderReceipts.registry.tieBreaker.map { it.name }
        val directions = BuilderReceipts.registry.tieBreaker.map { it.direction }

        assertEquals(listOf("builder_receipts.issued_at", "builder_receipts.id"), tieBreaker)
        assertEquals(listOf(null, null), directions)
    }

    // endregion

    // region column identity

    @Test
    fun `given columns of the same name from two tables, when the registry is built, then both are registered`() {
        val fields = BuilderShared.registry.fields.map { it.qualifiedName }

        assertEquals(
            listOf("builder_shared.title", "builder_sibling.title", "builder_sibling.id", "builder_shared.id"),
            fields
        )
    }

    // endregion

    // region rejected tables

    @Test
    fun `given no primary key and no declared tie-breaker, when the registry is built, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            object : Table("no_pk") {
                val a = long("a")
            }.run { sortFieldRegistry { field(a) } }
        }

        assertContains(exception.message.orEmpty(), "no_pk")
    }

    @Test
    fun `given the same column registered twice, when the registry is built, then IllegalArgumentException is thrown`() {
        val exception = assertFailsWith<IllegalArgumentException> {
            object : LongIdTable("dup") {
                val a = long("a")
            }.run {
                sortFieldRegistry {
                    field(a)
                    field(a, name = "other")
                }
            }
        }

        assertContains(exception.message.orEmpty(), "dup.a")
    }

    // endregion
}
