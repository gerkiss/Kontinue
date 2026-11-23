package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.SortCursorValueCodec
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldRegistry
import io.github.gerkiss.kontinue.core.TieBreakerField
import io.github.gerkiss.kontinue.exposed.utils.qualifiedName
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.EntityID

/**
 * Declares the sort fields of this table, and the tie-breaker that makes their order unique.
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
 *         tieBreaker(sequence)
 *     }
 * }
 * ```
 *
 * A tie-breaker derived from the primary key registers that key's columns as sort fields too, so a
 * client may order by them as well as page along them.
 *
 * The registry reads the table's columns and primary key while it is being built, so declare it
 * after them.
 *
 * @param block The declarations, made with [SortFieldRegistryBuilder.field] and
 * [SortFieldRegistryBuilder.tieBreaker]
 * @throws IllegalArgumentException if a declaration is rejected, the table has no primary key and no
 * tie-breaker is declared, or the result is not a valid [SortFieldRegistry]
 */
public fun Table.sortFieldRegistry(block: SortFieldRegistryBuilder.() -> Unit): SortFieldRegistry =
    SortFieldRegistryBuilder(this).apply(block).build()

/** Collects a table's sort fields and its tie-breaker. Obtained from [sortFieldRegistry]. */
@SortFieldRegistryDsl
public class SortFieldRegistryBuilder internal constructor(private val table: Table) {

    private val entries = mutableListOf<Entry>()

    /**
     * Registers a column as sortable by clients.
     *
     * The field is named after the column unless [name] says otherwise, and the column's own type
     * decides how its values are written into a cursor. Every sortable column type Exposed ships
     * with has a built-in codec, except `customEnumeration`, whose stored form only the code
     * declaring it knows. Pass a [valueCodec] for that, or for a column type of your own —
     * registering such a column without one fails as the registry is built, naming the column.
     *
     * @param column The column clients may sort by
     * @param name The name clients sort by, or null to use the column's own
     * @param valueCodec How this column's values travel in a cursor, or null for the built-in one
     * @throws IllegalArgumentException if [column] is already registered, or its type has no built-in
     * codec and no [valueCodec] is given
     */
    @JvmName("fieldNonNullableColumn")
    public fun <T : Comparable<T>> field(
        column: Column<T>,
        name: String? = null,
        valueCodec: SortCursorValueCodec<T>? = null
    ): Unit = add(column, sortField(column, name, valueCodec = valueCodec), tieBreakerDirection = null)

    /**
     * Registers a nullable column as sortable by clients.
     *
     * Whether such a sort is served at all is [PaginationConfig]'s decision, and where the null rows
     * are placed is [PaginationConfig.nullSortOrder]'s. A nullable column cannot be part of the
     * tie-breaker.
     *
     * @param column The nullable column clients may sort by
     * @param name The name clients sort by, or null to use the column's own
     * @param valueCodec How this column's values travel in a cursor, or null for the built-in one
     * @throws IllegalArgumentException if [column] is already registered, or its type has no built-in
     * codec and no [valueCodec] is given
     */
    @JvmName("fieldNullableColumn")
    public fun <T : Comparable<T>> field(
        column: Column<T?>,
        name: String? = null,
        valueCodec: SortCursorValueCodec<T>? = null
    ): Unit = add(column, sortField(column, name, valueCodec = valueCodec), tieBreakerDirection = null)

    /**
     * Registers an id column, which clients sort by the wrapped value rather than the `EntityID`.
     *
     * @param column The id column clients may sort by
     * @param name The name clients sort by, or null to use the column's own
     * @param valueCodec How the wrapped values travel in a cursor, or null for the built-in one
     * @throws IllegalArgumentException if [column] is already registered, or its type has no built-in
     * codec and no [valueCodec] is given
     */
    @JvmName("fieldEntityIdColumn")
    public fun <T : Comparable<T>> field(
        column: Column<EntityID<T>>,
        name: String? = null,
        valueCodec: SortCursorValueCodec<T>? = null
    ): Unit = add(column, sortField(column, name, valueCodec = valueCodec), tieBreakerDirection = null)

    /**
     * Registers a column as sortable and appends it to the tie-breaker, in declaration order.
     *
     * Declaring any tie-breaker replaces the primary key derivation entirely.
     *
     * There is no overload for a nullable column: rows sharing a null value would be ordered by
     * nothing, and a page boundary falling between them would skip or repeat rows. Such a column
     * can still be registered with [field].
     *
     * @param column The column to register and append to the tie-breaker
     * @param direction Direction for this tie-breaker field, or null to inherit the pagination default
     * @param name The name clients sort by, or null to use the column's own
     * @param valueCodec How this column's values travel in a cursor, or null for the built-in one
     * @throws IllegalArgumentException if [column] is already registered, or its type has no built-in
     * codec and no [valueCodec] is given
     */
    @JvmName("tieBreakerNonNullableColumn")
    public fun <T : Comparable<T>> tieBreaker(
        column: Column<T>,
        direction: SortDirection? = null,
        name: String? = null,
        valueCodec: SortCursorValueCodec<T>? = null
    ): Unit = add(column, sortField(column, name, valueCodec = valueCodec), tieBreakerDirection = Given(direction))

    /**
     * Registers an id column as sortable and appends it to the tie-breaker, in declaration order.
     * Clients sort by the value the `EntityID` wraps.
     *
     * Declaring any tie-breaker replaces the primary key derivation entirely.
     *
     * @param column The id column to register and append to the tie-breaker
     * @param direction Direction for this tie-breaker field, or null to inherit the pagination default
     * @param name The name clients sort by, or null to use the column's own
     * @param valueCodec How the wrapped values travel in a cursor, or null for the built-in one
     * @throws IllegalArgumentException if [column] is already registered, or its type has no built-in
     * codec and no [valueCodec] is given
     */
    @JvmName("tieBreakerEntityIdColumn")
    public fun <T : Comparable<T>> tieBreaker(
        column: Column<EntityID<T>>,
        direction: SortDirection? = null,
        name: String? = null,
        valueCodec: SortCursorValueCodec<T>? = null
    ): Unit = add(column, sortField(column, name, valueCodec = valueCodec), tieBreakerDirection = Given(direction))

    /** Returns the registry as declared, with the primary key as the tie-breaker when none was declared. */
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

        // A key column that is not already a field becomes one, because the next page continues
        // from its value and only a registered field can carry a value through a cursor.
        return primaryKeyColumns.map { column ->
            val existing = entries.firstOrNull { it.column == column }
                ?: Entry(column, sortFieldForErasedColumn(column), null).also { entries += it }

            TieBreakerField(existing.field.qualifiedName)
        }
    }

    /**
     * Columns are matched on identity rather than on their name, because a registry may
     * register columns of more than one table, and two tables commonly share a column name.
     */
    private fun add(column: Column<*>, field: SortField<*>, tieBreakerDirection: Given?) {
        val existing = entries.firstOrNull { it.column == column }

        require(existing == null) {
            "Column '${column.qualifiedName}' is already registered as sort field " +
                "'${existing?.field?.qualifiedName}'."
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

/** The DSL scope of [SortFieldRegistryBuilder]. */
@DslMarker
public annotation class SortFieldRegistryDsl
