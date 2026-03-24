package me.gkiss01.pagination.exposed

class SortFieldRegistry(
    tieBreakerField: SortField<*>,
    vararg otherFields: SortField<*>
) {
    private val allFields: List<SortField<*>> = listOf(tieBreakerField) + otherFields

    init {
        val duplicates = allFields.groupBy { it.qualifiedName }
            .filter { it.value.size > 1 }
            .keys

        require(duplicates.isEmpty()) { "Duplicate sort field names: ${duplicates.joinToString()}" }
    }

    /**
     * Looks up a registered sort field by name.
     *
     * Supports both simple names ("name") and qualified names ("users.name").
     *
     * @param name The field name from the sort request
     * @return The registered field definition, or null if not found
     */
    fun lookupField(name: String): SortField<*>? =
        allFields.firstOrNull { it.qualifiedName == name }
            ?: allFields.firstOrNull { it.name == name }
}