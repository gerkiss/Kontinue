package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.CompositeIdTable
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

// 1. LongIdTable: tie-breaker is the generated id, nothing to declare
private object BuilderBooks : LongIdTable("books"), SortableTable {
    val title = varchar("title", 255)
    val price = double("price").nullable()

    override val registry = sortFieldRegistry {
        field(title)
        field(price)
    }
}

// 2. Plain table with a single custom primary key
private object BuilderEvents : Table("events"), SortableTable {
    val eventId = long("event_id")
    val name = varchar("name", 100)
    override val primaryKey = PrimaryKey(eventId)

    override val registry = sortFieldRegistry {
        field(name)
    }
}

// 3. Plain table with a composite primary key
private object BuilderBookTags : Table("book_tags"), SortableTable {
    val bookId = long("book_id")
    val tagId = long("tag_id")
    val addedAt = long("added_at")
    override val primaryKey = PrimaryKey(bookId, tagId)

    override val registry = sortFieldRegistry {
        field(addedAt)
    }
}

// 4. CompositeIdTable: the same, through EntityID columns
private object BuilderMemberships : CompositeIdTable("memberships"), SortableTable {
    val orgId = long("org_id").entityId()
    val userId = long("user_id").entityId()
    val joinedAt = long("joined_at")
    override val primaryKey = PrimaryKey(orgId, userId)

    override val registry = sortFieldRegistry {
        field(joinedAt)
    }
}

// 5. No primary key: the tie-breaker has to be named, and it can carry a direction
private object BuilderAuditLog : Table("audit_log"), SortableTable {
    val occurredAt = long("occurred_at")
    val sequence = long("sequence")
    val actor = varchar("actor", 100)

    override val registry = sortFieldRegistry {
        field(actor)
        tieBreaker(occurredAt, SortDirection.DESC)
        tieBreaker(sequence, SortDirection.DESC)
    }
}

// 6. Renamed sort field: the derived tie-breaker follows the rename
private object BuilderRenamed : LongIdTable("renamed"), SortableTable {
    val title = varchar("title", 255)

    override val registry = sortFieldRegistry {
        field(id, name = "book")
        field(title)
    }
}

// 7. Primary key that should not be the tie-breaker: explicit declaration wins
private object BuilderSnapshots : LongIdTable("snapshots"), SortableTable {
    val takenAt = long("taken_at")

    override val registry = sortFieldRegistry {
        field(id)
        tieBreaker(takenAt, SortDirection.DESC)
    }
}

class SortFieldRegistryBuilderTest {

    @Test
    fun `generated id becomes the tie-breaker`() {
        assertEquals(listOf("books.id"), BuilderBooks.registry.tieBreaker.map { it.name })
        assertEquals(listOf(null), BuilderBooks.registry.tieBreaker.map { it.direction })
        assertEquals(listOf("title", "price", "id"), BuilderBooks.registry.fields.map { it.name })
    }

    @Test
    fun `custom single primary key becomes the tie-breaker`() {
        assertEquals(listOf("events.event_id"), BuilderEvents.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `composite primary key becomes the tie-breaker in key order`() {
        assertEquals(listOf("book_tags.book_id", "book_tags.tag_id"), BuilderBookTags.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `composite entity id becomes the tie-breaker in key order`() {
        assertEquals(listOf("memberships.org_id", "memberships.user_id"), BuilderMemberships.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `declared tie-breakers keep their order and direction`() {
        assertEquals(listOf("audit_log.occurred_at", "audit_log.sequence"), BuilderAuditLog.registry.tieBreaker.map { it.name })
        assertEquals(
            listOf(SortDirection.DESC, SortDirection.DESC),
            BuilderAuditLog.registry.tieBreaker.map { it.direction }
        )
    }

    @Test
    fun `renaming a primary key column renames the derived tie-breaker`() {
        assertEquals(listOf("renamed.book"), BuilderRenamed.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `declaring a tie-breaker replaces primary key derivation`() {
        assertEquals(listOf("snapshots.taken_at"), BuilderSnapshots.registry.tieBreaker.map { it.name })
        assertEquals(listOf("id", "taken_at"), BuilderSnapshots.registry.fields.map { it.name })
    }

    @Test
    fun `table without primary key and without declared tie-breaker fails`() {
        val failure = assertFailsWith<IllegalArgumentException> {
            object : Table("no_pk") {
                val a = long("a")
            }.run { sortFieldRegistry { field(a) } }
        }

        assertEquals(true, failure.message?.contains("no primary key"))
    }

    @Test
    fun `registering the same column twice fails`() {
        assertFailsWith<IllegalArgumentException> {
            object : LongIdTable("dup") {
                val a = long("a")
            }.run { sortFieldRegistry { field(a); field(a, name = "other") } }
        }
    }
}
