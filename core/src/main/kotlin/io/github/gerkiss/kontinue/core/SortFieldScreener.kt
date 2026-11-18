package io.github.gerkiss.kontinue.core

/**
 * The requested sorts this query is willing to serve, and the ones it drops.
 *
 * @param supported The sorts that name a field the query exposes, qualified with the table the
 * name resolved to, in the order they were requested
 * @param ignored The sorts dropped because their field is not registered, keeping the name the
 * client wrote since no registry could qualify it
 * @param duplicates The sorts dropped because an earlier or later one resolved to the same field
 */
public data class ScreenedSorts(
    val supported: List<SortSpec>,
    val ignored: List<SortSpec>,
    val duplicates: List<SortSpec>
)

/**
 * Decides which of the client's sorts a query may order by, before any plan is made of them.
 *
 * Resolving a name is what makes the rest possible, so it happens here: "title" and "books.title"
 * are the same field once a registry has been asked, and only then can they be told apart from two
 * genuinely different sorts.
 *
 * This runs ahead of [SortPlanBuilder] on purpose. The plan appends the tie-breaker and drops
 * whatever follows it, so a sort screened out later would be judged by where it happened to sit in
 * the request rather than by whether the query knows it at all.
 */
public interface SortFieldScreener {

    /**
     * Resolves [sorts] against [registries] and applies the configured policies to them.
     *
     * @param config Supplies the policies for unregistered, nullable and duplicate sorts
     * @param registries The query's registries, in the order a bare name is looked up in
     * @param sorts The client's sorts, as parsed
     * @throws InvalidSortException if a policy refuses a sort
     */
    public fun screen(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): ScreenedSorts
}

/**
 * Resolves each sort against the registries in order, through [SortFieldRegistry.lookupField], and
 * qualifies the ones that resolve. Then it applies the configured policies:
 *
 * - a field no registry knows is refused with an [InvalidSortException] under
 *   [UnsupportedSortFieldPolicy.ERROR], and listed in [ScreenedSorts.ignored] under
 *   [UnsupportedSortFieldPolicy.IGNORE];
 * - a nullable field is refused with an [InvalidSortException] under [NullableSortFieldPolicy.ERROR];
 * - a field named twice is refused under [DuplicateSortPolicy.ERROR]; under
 *   [DuplicateSortPolicy.FIRST_WINS] or [DuplicateSortPolicy.LAST_WINS] one is kept and the others are
 *   listed in [ScreenedSorts.duplicates].
 */
public object DefaultSortFieldScreener : SortFieldScreener {

    override fun screen(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): ScreenedSorts {
        val resolved = applyUnsupportedSortFieldPolicy(config, registries, sorts)
        val deduplicated = applyDuplicateSortPolicy(config, resolved.supported)

        return ScreenedSorts(
            supported = deduplicated.kept,
            ignored = resolved.ignored,
            duplicates = deduplicated.duplicates
        )
    }

    /** The sorts a registry knows, qualified with the field they resolved to, and the rest. */
    private data class ResolvedSorts(
        val supported: List<SortSpec>,
        val ignored: List<SortSpec>
    )

    private fun applyUnsupportedSortFieldPolicy(
        config: PaginationConfig,
        registries: List<SortFieldRegistry>,
        sorts: List<SortSpec>
    ): ResolvedSorts {
        val supported = mutableListOf<SortSpec>()
        val ignored = mutableListOf<SortSpec>()

        for (sort in sorts) {
            val field = registries.firstNotNullOfOrNull { it.lookupField(sort.field) }

            if (field == null) {
                when (config.unsupportedSortFieldPolicy) {
                    UnsupportedSortFieldPolicy.ERROR -> throw InvalidSortException(
                        "Sort field '${sort.field}' is not registered by any of this query's tables."
                    )

                    UnsupportedSortFieldPolicy.IGNORE -> ignored += sort
                }

                continue
            }

            if (field.reference.isNullable && config.nullableSortFieldPolicy == NullableSortFieldPolicy.ERROR) {
                throw InvalidSortException(
                    "Sort field '${sort.field}' is nullable, which this configuration does not allow. " +
                        "Set nullableSortFieldPolicy to ALLOW, or sort by a non-nullable field."
                )
            }

            supported += sort.copy(field = field.qualifiedName)
        }

        return ResolvedSorts(supported = supported, ignored = ignored)
    }

    /** The sorts that name each field once, and the ones a policy discarded to get there. */
    private data class DeduplicatedSorts(
        val kept: List<SortSpec>,
        val duplicates: List<SortSpec>
    )

    private fun applyDuplicateSortPolicy(config: PaginationConfig, sorts: List<SortSpec>): DeduplicatedSorts =
        when (config.duplicateSortPolicy) {
            DuplicateSortPolicy.ERROR -> {
                val seen = HashSet<String>(sorts.size)
                val dup = sorts.firstOrNull { !seen.add(it.field) }?.field
                if (dup != null) {
                    throw InvalidSortException(
                        "Sort field '$dup' is requested more than once. " +
                            "Set duplicateSortPolicy to FIRST_WINS, or request it once."
                    )
                }
                DeduplicatedSorts(kept = sorts, duplicates = emptyList())
            }

            DuplicateSortPolicy.FIRST_WINS -> {
                val seen = HashSet<String>(sorts.size)
                val (kept, duplicates) = sorts.partition { seen.add(it.field) }
                DeduplicatedSorts(kept = kept, duplicates = duplicates)
            }

            DuplicateSortPolicy.LAST_WINS -> {
                val seen = HashSet<String>(sorts.size)
                val (kept, duplicates) = sorts.reversed().partition { seen.add(it.field) }
                DeduplicatedSorts(kept = kept.reversed(), duplicates = duplicates.reversed())
            }
        }
}
