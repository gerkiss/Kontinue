package io.github.gerkiss.kontinue.core

/**
 * A named collection of sort fields, typically one per table.
 *
 * @param fields The sort fields exposed to clients by name
 * @param tieBreaker The fields that make the sort order unique over the result set, applied in
 * the given order after the client's own sorts. Every name must resolve through [lookupField].
 * Leaving it empty declares none, and a query ordered by no tie-breaker at all cannot be paged —
 * deriving one is the framework integration's business, see the `sortFieldRegistry` builder in
 * the Exposed module.
 * @throws IllegalArgumentException if no field is declared, two fields share a qualified name, or a
 * tie-breaker component is not a registered field, is named twice, or is nullable
 */
public data class SortFieldRegistry(
    val fields: List<SortField<*>>,
    val tieBreaker: List<TieBreakerField> = emptyList()
) {
    public constructor(vararg fields: SortField<*>) : this(fields.toList())

    init {
        require(fields.isNotEmpty()) {
            "A sort field registry must declare at least one field."
        }

        val duplicates = fields.groupBy { it.qualifiedName }
            .filter { it.value.size > 1 }
            .keys

        require(duplicates.isEmpty()) {
            "Sort field names must be unique, but these are declared more than once: ${duplicates.joinToString()}."
        }

        val unregistered = tieBreaker.filter { lookupField(it.name) == null }.map { it.name }

        require(unregistered.isEmpty()) {
            "Tie-breaker fields must be registered sort fields, but these are not: ${unregistered.joinToString()}."
        }

        // Compared after lookup, so that "id" and "test.id" are recognised as the same field.
        val duplicateTieBreakers = tieBreaker.mapNotNull { lookupField(it.name) }
            .groupBy { it.qualifiedName }
            .filter { it.value.size > 1 }
            .keys

        require(duplicateTieBreakers.isEmpty()) {
            "Each tie-breaker must name a different sort field, but these are named more than once: " +
                "${duplicateTieBreakers.joinToString()}."
        }

        val nullableTieBreakers = tieBreaker.mapNotNull { lookupField(it.name) }
            .filter { it.reference.isNullable }
            .map { it.qualifiedName }

        require(nullableTieBreakers.isEmpty()) {
            "Tie-breaker fields must not be nullable, because rows sharing a null value are " +
                "ordered by nothing and a page boundary can fall between them: " +
                "${nullableTieBreakers.joinToString()}. Use a non-nullable field."
        }
    }

    /**
     * The field [name] resolves to, or null if this registry has none.
     *
     * A qualified name ("books.title") is matched before a bare one ("title"), so a client may
     * write either, and a query joining two tables that both expose "title" can still address each
     * side on its own.
     */
    public fun lookupField(name: String): SortField<*>? =
        fields.firstOrNull { it.qualifiedName == name }
            ?: fields.firstOrNull { it.name == name }
}
