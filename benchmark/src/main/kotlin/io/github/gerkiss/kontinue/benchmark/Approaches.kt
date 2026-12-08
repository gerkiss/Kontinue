package io.github.gerkiss.kontinue.benchmark

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.PaginationConfig
import io.github.gerkiss.kontinue.core.PredicateMode
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.exposed.paginated
import org.jetbrains.exposed.v1.core.ResultRow

/** One way of fetching a page, timed against the others at the same depths. */
internal interface Approach {

    /** The column header the report gives this approach's times. */
    val label: String

    /**
     * Returns the call to time: one that fetches the [pageSize] rows of [case] that start at
     * [offset]. What a client already holds before it asks, such as the cursor, is prepared here and
     * not timed.
     */
    fun prepare(case: Case, offset: Int, pageSize: Int): () -> List<ResultRow>
}

/** Skips the rows before the page with an OFFSET, ordered as the case declares. */
internal object OffsetPaging : Approach {
    override val label = "`OFFSET`"

    override fun prepare(case: Case, offset: Int, pageSize: Int): () -> List<ResultRow> = {
        case.queryInOrder().limit(pageSize).offset(offset.toLong()).toList()
    }
}

/** Kontinue's cursor in predicate [mode], starting from the cursor of the page before. */
internal class CursorPaging(private val mode: PredicateMode, override val label: String) : Approach {

    override fun prepare(case: Case, offset: Int, pageSize: Int): () -> List<ResultRow> {
        val defaults = PaginationConfig(maxPageSize = pageSize, predicateMode = mode)
        val pagination = Pagination(defaults.copy(nullSortOrder = case.nullSortOrder ?: defaults.nullSortOrder))
        val cursor = cursorBefore(case, pagination, offset)
        val request = pagination.normalizeRequest(
            RawPageRequest(pageSize = pageSize.toString(), cursor = cursor, sorts = case.requestSorts)
        )

        return { case.query().paginated(pagination, request).items }
    }

    /**
     * Returns the cursor a client holds after the page that ends just before [offset]: the next
     * cursor Kontinue writes for a one-row page holding the row before [offset].
     */
    private fun cursorBefore(case: Case, pagination: Pagination, offset: Int): String {
        val request = pagination.normalizeRequest(
            RawPageRequest(pageSize = "1", cursor = null, sorts = case.requestSorts)
        )
        val page = case.query().offset(offset - 1L).paginated(pagination, request)

        return checkNotNull(page.nextCursor) { "${case.title}: no row follows offset $offset." }
    }
}

/** The approaches every case is timed with, in the order the report shows them. The first is the one the others must match. */
internal val approaches: List<Approach> = listOf(
    OffsetPaging,
    CursorPaging(PredicateMode.NORMAL, "Normal mode"),
    CursorPaging(PredicateMode.FAST, "Fast mode")
)
