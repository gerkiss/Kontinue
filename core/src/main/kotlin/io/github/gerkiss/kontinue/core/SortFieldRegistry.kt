package io.github.gerkiss.kontinue.core

public data class SortFieldRegistry(
    val fields: List<SortField<*>>
) {
    public constructor(vararg fields: SortField<*>) : this(fields.toList())

    init {
        require(fields.isNotEmpty()) { "SortFieldRegistry must have at least one field" }

        val duplicates = fields.groupBy { it.qualifiedName }
            .filter { it.value.size > 1 }
            .keys

        require(duplicates.isEmpty()) { "Duplicate sort field names: ${duplicates.joinToString()}" }
    }

    /**
     * Looks up a registered sort field by name.
     *
     * Supports both simple names ("name") and qualified names ("table.name").
     *
     * @param name The field name from the sort request
     * @return The registered field definition, or null if not found
     */
    public fun lookupField(name: String): SortField<*>? =
        fields.firstOrNull { it.qualifiedName == name }
            ?: fields.firstOrNull { it.name == name }
}