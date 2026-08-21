package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.TieBreakerField
import io.github.gerkiss.kontinue.exposed.utils.qualifiedName
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID

/**
 * Declares the sort fields of this table, and the tie-breaker that makes their order
 * deterministic.
 *
 * When no [SortFieldRegistryBuilder.tieBreaker] is declared, the table's primary key becomes the
 * tie-breaker, which covers composite keys as well:
 *
 * ```kotlin
 * object Books : LongIdTable("books"), SortableTable {
 *     val title = varchar("title", 255)
 *
 *     override val registry = sortFieldRegistry {
 *         field(title)
 *     }
 * }
 * ```
 *
 * Tables without a primary key have to name their tie-breaker:
 *
 * ```kotlin
 * object AuditLog : Table("audit_log"), SortableTable {
 *     val occurredAt = timestamp("occurred_at")
 *     val sequence = long("sequence")
 *
 *     override val registry = sortFieldRegistry {
 *         tieBreaker(occurredAt, SortDirection.DESC)
 *         tieBreaker(sequence, SortDirection.DESC)
 *     }
 * }
 * ```
 *
 * The registry reads the table's columns and primary key while it is being built, so declare it
 * after them.
 */
public fun Table.sortFieldRegistry(block: SortFieldRegistryBuilder.() -> Unit): SortFieldRegistry =
    SortFieldRegistryBuilder(this).apply(block).build()

@SortFieldRegistryDsl
public class SortFieldRegistryBuilder internal constructor(private val table: Table) {

    private val entries = mutableListOf<Entry>()

    /** Registers a column as sortable by clients. */
    @JvmName("fieldNonNullableColumn")
    public fun <T : Comparable<T>> field(
        column: Column<T>,
        name: String? = null,
        mapper: ColumnValueMapper<T>? = null
    ): Unit = add(column, sortField(column, name, mapper = mapper), tieBreakerDirection = null)

    @JvmName("fieldNullableColumn")
    public fun <T : Comparable<T>> field(
        column: Column<T?>,
        name: String? = null,
        mapper: ColumnValueMapper<T>? = null
    ): Unit = add(column, sortField(column, name, mapper = mapper), tieBreakerDirection = null)

    @JvmName("fieldEntityIdColumn")
    public fun <T : Comparable<T>> field(
        column: Column<EntityID<T>>,
        name: String? = null,
        mapper: ColumnValueMapper<T>? = null
    ): Unit = add(column, sortField(column, name, mapper = mapper), tieBreakerDirection = null)

    /**
     * Registers a column as sortable and appends it to the tie-breaker, in declaration order.
     *
     * Declaring any tie-breaker replaces the primary key derivation entirely.
     *
     * @param direction Direction for this component, or null to inherit the pagination default
     */
    @JvmName("tieBreakerNonNullableColumn")
    public fun <T : Comparable<T>> tieBreaker(
        column: Column<T>,
        direction: SortDirection? = null,
        name: String? = null,
        mapper: ColumnValueMapper<T>? = null
    ): Unit = add(column, sortField(column, name, mapper = mapper), tieBreakerDirection = Given(direction))

    @JvmName("tieBreakerNullableColumn")
    public fun <T : Comparable<T>> tieBreaker(
        column: Column<T?>,
        direction: SortDirection? = null,
        name: String? = null,
        mapper: ColumnValueMapper<T>? = null
    ): Unit = add(column, sortField(column, name, mapper = mapper), tieBreakerDirection = Given(direction))

    @JvmName("tieBreakerEntityIdColumn")
    public fun <T : Comparable<T>> tieBreaker(
        column: Column<EntityID<T>>,
        direction: SortDirection? = null,
        name: String? = null,
        mapper: ColumnValueMapper<T>? = null
    ): Unit = add(column, sortField(column, name, mapper = mapper), tieBreakerDirection = Given(direction))

    internal fun build(): SortFieldRegistry {
        val declared = entries.filter { it.tieBreakerDirection != null }

        val tieBreaker = if (declared.isEmpty()) {
            primaryKeyTieBreaker()
        } else {
            declared.map { TieBreakerField(it.field.qualifiedName, it.tieBreakerDirection?.direction) }
        }

        return SortFieldRegistry(entries.map { it.field }, tieBreaker)
    }

    private fun primaryKeyTieBreaker(): List<TieBreakerField> {
        val primaryKeyColumns = table.primaryKey?.columns?.toList().orEmpty()

        require(primaryKeyColumns.isNotEmpty()) {
            "Table '${table.tableName}' has no primary key to derive a tie-breaker from. " +
                "Declare one explicitly with tieBreaker(...), or make sure the registry is " +
                "declared after the primaryKey property."
        }

        // DECISION: primary key columns are registered as client-sortable. Make this
        // configurable once there is a use case for a tie-breaker that stays hidden.
        return primaryKeyColumns.map { column ->
            val existing = entries.firstOrNull { it.column == column }
                ?: Entry(column, sortFieldForErasedColumn(column), null).also { entries += it }

            TieBreakerField(existing.field.qualifiedName)
        }
    }

    /**
     * Columns are matched on identity rather than on their bare name, because a registry may
     * register columns of more than one table, and two tables commonly share a column name.
     */
    private fun add(column: Column<*>, field: SortField<*>, tieBreakerDirection: Given?) {
        val existing = entries.firstOrNull { it.column == column }

        require(existing == null) {
            "Column '${column.qualifiedName}' is already registered as sort field " +
                "'${existing?.field?.qualifiedName}'"
        }

        entries += Entry(column, field, tieBreakerDirection)
    }

    private class Entry(
        val column: Column<*>,
        val field: SortField<*>,
        val tieBreakerDirection: Given?
    )

    /** Distinguishes "no direction given, inherit the default" from "not a tie-breaker". */
    private class Given(val direction: SortDirection?)
}

@DslMarker
public annotation class SortFieldRegistryDsl
