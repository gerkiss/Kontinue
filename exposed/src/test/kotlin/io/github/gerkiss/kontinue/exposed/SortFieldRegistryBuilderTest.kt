package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortDirection
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.CompositeIdTable
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Tie-breaker is the generated id, nothing to declare. */
private object BuilderBooks : LongIdTable("books"), SortableTable {
    val title = varchar("title", 255)
    val price = double("price").nullable()

    override val registry = sortFieldRegistry {
        field(title)
        field(price)
    }
}

/** Plain table with a single custom primary key. */
private object BuilderEvents : Table("events"), SortableTable {
    val eventId = long("event_id")
    val name = varchar("name", 100)
    override val primaryKey = PrimaryKey(eventId)

    override val registry = sortFieldRegistry {
        field(name)
    }
}

/** Plain table with a composite primary key. */
private object BuilderBookTags : Table("book_tags"), SortableTable {
    val bookId = long("book_id")
    val tagId = long("tag_id")
    val addedAt = long("added_at")
    override val primaryKey = PrimaryKey(bookId, tagId)

    override val registry = sortFieldRegistry {
        field(addedAt)
    }
}

/** The same composite key, but through EntityID columns. */
private object BuilderMemberships : CompositeIdTable("memberships"), SortableTable {
    val orgId = long("org_id").entityId()
    val userId = long("user_id").entityId()
    val joinedAt = long("joined_at")
    override val primaryKey = PrimaryKey(orgId, userId)

    override val registry = sortFieldRegistry {
        field(joinedAt)
    }
}

/** No primary key, so the tie-breaker has to be named, and it can carry a direction. */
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

/** Renamed sort field, which the derived tie-breaker has to follow. */
private object BuilderRenamed : LongIdTable("renamed"), SortableTable {
    val title = varchar("title", 255)

    override val registry = sortFieldRegistry {
        field(id, name = "book")
        field(title)
    }
}

/** Another table whose column names collide with the ones registered below. */
private object BuilderSibling : LongIdTable("sibling") {
    val title = varchar("title", 255)
}

/**
 * A registry is not limited to its own table's columns, and column names repeat across tables.
 * Neither the duplicate check nor the key derivation may confuse a sibling's column with its own.
 */
private object BuilderShared : LongIdTable("shared"), SortableTable {
    val title = varchar("title", 255)

    override val registry = sortFieldRegistry {
        field(title)
        field(BuilderSibling.title)
        field(BuilderSibling.id)
    }
}

/** Primary key that should not be the tie-breaker, so the declaration has to override it. */
private object BuilderSnapshots : LongIdTable("snapshots"), SortableTable {
    val takenAt = long("taken_at")

    override val registry = sortFieldRegistry {
        field(id)
        tieBreaker(takenAt, SortDirection.DESC)
    }
}

class SortFieldRegistryBuilderTest {

    // region Tie-breaker derived from the primary key

    @Test
    fun `given a generated id, when the registry is built, then it is both the tie-breaker and a sortable field`() {
        assertEquals(listOf("books.id"), BuilderBooks.registry.tieBreaker.map { it.name })
        assertEquals(listOf(null), BuilderBooks.registry.tieBreaker.map { it.direction })
        assertEquals(listOf("title", "price", "id"), BuilderBooks.registry.fields.map { it.name })
    }

    @Test
    fun `given a custom single-column primary key, when the registry is built, then that key is the tie-breaker`() {
        assertEquals(listOf("events.event_id"), BuilderEvents.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `given a composite primary key, when the registry is built, then the tie-breaker follows the key order`() {
        assertEquals(listOf("book_tags.book_id", "book_tags.tag_id"), BuilderBookTags.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `given a composite entity id, when the registry is built, then the tie-breaker follows the key order`() {
        assertEquals(listOf("memberships.org_id", "memberships.user_id"), BuilderMemberships.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `given a renamed primary key column, when the registry is built, then the tie-breaker uses the new name`() {
        assertEquals(listOf("renamed.book"), BuilderRenamed.registry.tieBreaker.map { it.name })
    }

    @Test
    fun `given another table's identically named key registered, when the registry is built, then the own key is the tie-breaker`() {
        assertEquals(listOf("shared.id"), BuilderShared.registry.tieBreaker.map { it.name })
    }

    // endregion

    // region Declared tie-breaker

    @Test
    fun `given declared tie-breakers, when the registry is built, then their order and direction are kept`() {
        assertEquals(listOf("audit_log.occurred_at", "audit_log.sequence"), BuilderAuditLog.registry.tieBreaker.map { it.name })
        assertEquals(
            listOf(SortDirection.DESC, SortDirection.DESC),
            BuilderAuditLog.registry.tieBreaker.map { it.direction }
        )
    }

    @Test
    fun `given a declared tie-breaker on a table with a primary key, when the registry is built, then the declaration wins`() {
        assertEquals(listOf("snapshots.taken_at"), BuilderSnapshots.registry.tieBreaker.map { it.name })
        assertEquals(listOf("id", "taken_at"), BuilderSnapshots.registry.fields.map { it.name })
    }

    // endregion

    // region Column identity

    @Test
    fun `given columns of the same name from two tables, when the registry is built, then both are registered`() {
        assertEquals(
            listOf("shared.title", "sibling.title", "sibling.id", "shared.id"),
            BuilderShared.registry.fields.map { it.qualifiedName }
        )
    }

    // endregion

    // region Rejected tables

    @Test
    fun `given no primary key and no declared tie-breaker, when the registry is built, then throws`() {
        val failure = assertFailsWith<IllegalArgumentException> {
            object : Table("no_pk") {
                val a = long("a")
            }.run { sortFieldRegistry { field(a) } }
        }

        assertEquals(true, failure.message?.contains("no primary key"))
    }

    @Test
    fun `given the same column registered twice, when the registry is built, then throws`() {
        val failure = assertFailsWith<IllegalArgumentException> {
            object : LongIdTable("dup") {
                val a = long("a")
            }.run { sortFieldRegistry { field(a); field(a, name = "other") } }
        }

        assertEquals(
            "Column 'dup.a' is already registered as sort field 'dup.a'",
            failure.message
        )
    }

    // endregion
}
