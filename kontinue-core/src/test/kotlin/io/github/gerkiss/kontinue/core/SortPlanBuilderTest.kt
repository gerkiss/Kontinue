package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.anchor
import io.github.gerkiss.kontinue.core.helpers.assertAddedCount
import io.github.gerkiss.kontinue.core.helpers.assertHasAdded
import io.github.gerkiss.kontinue.core.helpers.assertHasApplied
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyAddedInOrder
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyApplied
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyAppliedInOrder
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyRemovedInOrder
import io.github.gerkiss.kontinue.core.helpers.assertHasRemoved
import io.github.gerkiss.kontinue.core.helpers.assertRemovedCount
import io.github.gerkiss.kontinue.core.helpers.cursor
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class SortPlanBuilderTest {

    private val builder = DefaultSortPlanBuilder

    private fun build(
        config: PaginationConfig = paginationConfig(),
        tieBreaker: List<TieBreakerField> = listOf(TieBreakerField("id")),
        sorts: List<SortSpec> = emptyList(),
        cursor: SortCursor? = null
    ) = builder.build(config, tieBreaker, sorts, cursor)

    // region tie-breaker application

    @Test
    fun `given no sorts, when plan is built, then only the tie-breaker is present`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(config = config, sorts = emptyList())

        result.assertHasOnlyApplied(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given sorts without the tie-breaker, when plan is built, then the tie-breaker is appended at the end`() {
        val result = build(sorts = listOf(sort("name")))

        result.assertHasOnlyAppliedInOrder(sort("name"), sort("id"))
    }

    @Test
    fun `given the tie-breaker as the last sort, when plan is built, then the sorts are unchanged`() {
        val result = build(
            sorts = listOf(sort("name"), sort("id"))
        )

        result.assertHasOnlyAppliedInOrder(sort("name"), sort("id"))
    }

    @Test
    fun `given an empty tie-breaker, when plan is built, then the sorts are left untouched`() {
        val result = build(tieBreaker = emptyList(), sorts = listOf(sort("name")))

        result.assertHasOnlyApplied(sort("name"))
    }

    // endregion

    // region composite tie-breaker

    @Test
    fun `given a composite tie-breaker and no sorts, when plan is built, then all components are present in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = emptyList()
        )

        result.assertHasOnlyAppliedInOrder(
            sort("user_id", SortDirection.ASC),
            sort("org_id", SortDirection.ASC)
        )
    }

    @Test
    fun `given a composite tie-breaker partially requested, when plan is built, then only the missing components are appended`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = listOf(sort("org_id", SortDirection.DESC), sort("name", SortDirection.ASC))
        )

        result.assertHasOnlyAppliedInOrder(
            sort("org_id", SortDirection.DESC),
            sort("name", SortDirection.ASC),
            sort("user_id", SortDirection.ASC)
        )
    }

    // endregion

    // region dropped sorts

    @Test
    fun `given the tie-breaker in the middle of the sorts, when plan is built, then the sorts after it are dropped`() {
        val result = build(
            sorts = listOf(
                sort("name"),
                sort("id"),
                sort("title")
            )
        )

        result.assertHasOnlyAppliedInOrder(sort("name"), sort("id"))
    }

    @Test
    fun `given a composite tie-breaker in the middle of the sorts, when plan is built, then the sorts after its last component are dropped`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = listOf(
                sort("org_id"),
                sort("user_id"),
                sort("name")
            )
        )

        result.assertHasOnlyAppliedInOrder(sort("org_id"), sort("user_id"))
    }

    // endregion

    // region tie-breaker direction

    @Test
    fun `given a descending sort and a tie-breaker without direction, when plan is built, then the tie-breaker is descending`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(config = config, sorts = listOf(sort("name", SortDirection.DESC)))

        result.assertHasOnlyAppliedInOrder(
            sort("name", SortDirection.DESC),
            sort("id", SortDirection.DESC)
        )
    }

    @Test
    fun `given an ascending sort and the DESC default direction, when plan is built, then the tie-breaker is ascending`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("name", SortDirection.ASC)))

        result.assertHasOnlyAppliedInOrder(
            sort("name", SortDirection.ASC),
            sort("id", SortDirection.ASC)
        )
    }

    @Test
    fun `given no sorts and the DESC default direction, when plan is built, then the tie-breaker is descending`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = emptyList())

        result.assertHasOnlyApplied(sort("id", SortDirection.DESC))
    }

    @Test
    fun `given an ascending sort and a tie-breaker declared descending, when plan is built, then the tie-breaker is descending`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("id", SortDirection.DESC)),
            sorts = listOf(sort("name", SortDirection.ASC))
        )

        result.assertHasApplied(sort("id", SortDirection.DESC))
    }

    @Test
    fun `given a descending sort and a composite tie-breaker without directions, when plan is built, then every component is descending`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = listOf(sort("name", SortDirection.DESC))
        )

        result.assertHasOnlyAppliedInOrder(
            sort("name", SortDirection.DESC),
            sort("user_id", SortDirection.DESC),
            sort("org_id", SortDirection.DESC)
        )
    }

    @Test
    fun `given a descending sort and a composite tie-breaker whose first component is declared ascending, when plan is built, then the second component follows the first`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("user_id", SortDirection.ASC), TieBreakerField("org_id")),
            sorts = listOf(sort("name", SortDirection.DESC))
        )

        result.assertHasOnlyAppliedInOrder(
            sort("name", SortDirection.DESC),
            sort("user_id", SortDirection.ASC),
            sort("org_id", SortDirection.ASC)
        )
    }

    @Test
    fun `given the tie-breaker requested ascending and the DESC default direction, when plan is built, then the tie-breaker stays ascending`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("id", SortDirection.ASC)))

        result.assertHasOnlyApplied(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given the tie-breaker requested ascending and declared descending, when plan is built, then the tie-breaker stays ascending`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("id", SortDirection.DESC)),
            sorts = listOf(sort("id", SortDirection.ASC))
        )

        result.assertHasOnlyApplied(sort("id", SortDirection.ASC))
    }

    // endregion

    // region removed and added sorts

    @Test
    fun `given sorts without the tie-breaker, when plan is built, then the tie-breaker appears in the added sorts`() {
        val result = build(sorts = listOf(sort("name")))

        result.assertHasAdded(sort("id"))
        result.assertRemovedCount(0)
    }

    @Test
    fun `given a composite tie-breaker and no sorts, when plan is built, then the added sorts keep the tie-breaker order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = emptyList()
        )

        result.assertHasOnlyAddedInOrder(
            sort("user_id", SortDirection.ASC),
            sort("org_id", SortDirection.ASC)
        )
    }

    @Test
    fun `given the tie-breaker in the middle of the sorts, when plan is built, then the sorts after it appear in the removed sorts`() {
        val result = build(
            sorts = listOf(
                sort("name"),
                sort("id"),
                sort("title")
            )
        )

        result.assertHasRemoved(sort("title"))
        result.assertAddedCount(0)
    }

    @Test
    fun `given several sorts after the tie-breaker, when plan is built, then the removed sorts keep the request order`() {
        val result = build(
            sorts = listOf(
                sort("id", SortDirection.ASC),
                sort("title", SortDirection.ASC),
                sort("name", SortDirection.DESC)
            )
        )

        result.assertHasOnlyRemovedInOrder(
            sort("title", SortDirection.ASC),
            sort("name", SortDirection.DESC)
        )
    }

    @Test
    fun `given the tie-breaker as the last sort, when plan is built, then no sorts are added or removed`() {
        val result = build(
            sorts = listOf(sort("name"), sort("id"))
        )

        result.assertAddedCount(0)
        result.assertRemovedCount(0)
    }

    @Test
    fun `given the tie-breaker as the last sort and a matching cursor, when plan is built, then no sorts are added or removed`() {
        val cursor = cursor(
            anchor("name", value = "Alice"),
            anchor("id", value = "42")
        )

        val result = build(sorts = listOf(sort("name"), sort("id")), cursor = cursor)

        result.assertAddedCount(0)
        result.assertRemovedCount(0)
    }

    // endregion

    // region cursor binding

    @Test
    fun `given no cursor, when plan is built, then no sort carries a pivot value`() {
        val result = build(sorts = listOf(sort("name")), cursor = null)

        result.assertHasApplied(
            sort("name", pivotValue = null),
            sort("id", pivotValue = null)
        )
    }

    @Test
    fun `given a matching cursor, when plan is built, then each sort carries its anchor's value as pivot`() {
        val cursor = cursor(
            anchor("name", value = "Alice"),
            anchor("id", value = "42")
        )

        val result = build(sorts = listOf(sort("name")), cursor = cursor)

        result.assertHasApplied(
            sort("name", pivotValue = "Alice"),
            sort("id", pivotValue = "42")
        )
    }

    @Test
    fun `given a matching cursor with null values, when plan is built, then each sort carries a null pivot value`() {
        val cursor = cursor(
            anchor("name", value = null),
            anchor("id", value = null)
        )

        val result = build(sorts = listOf(sort("name")), cursor = cursor)

        result.assertHasApplied(
            sort("name", pivotValue = null),
            sort("id", pivotValue = null)
        )
    }

    @Test
    fun `given a matching cursor and sorts without the tie-breaker, when plan is built, then the added tie-breaker carries its anchor's value as pivot`() {
        val cursor = cursor(
            anchor("name", value = "Alice"),
            anchor("id", value = "42")
        )

        val result = build(sorts = listOf(sort("name")), cursor = cursor)

        result.assertHasAdded(sort("id", pivotValue = "42"))
    }

    // endregion

    // region cursor rejection

    @Test
    fun `given a cursor with the same fields in a different order, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(
            anchor("id", value = "42"),
            anchor("name", value = "Alice")
        )

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name")), cursor = cursor)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "id,asc, name,asc")
        assertContains(message, "name,asc, id,asc")
    }

    @Test
    fun `given a cursor with another direction on a field, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(
            anchor("name", SortDirection.DESC, value = "Alice"),
            anchor("id", SortDirection.ASC, value = "42")
        )

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "name,desc")
        assertContains(message, "name,asc")
    }

    @Test
    fun `given a cursor missing the last anchor, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(anchor("name", value = "Alice"))

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name")), cursor = cursor)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "[name,asc]")
        assertContains(message, "name,asc, id,asc")
    }

    @Test
    fun `given a cursor with an extra anchor at the end, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(
            anchor("name", value = "Alice"),
            anchor("id", value = "42"),
            anchor("title", value = "Dune")
        )

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name")), cursor = cursor)
        }

        assertContains(exception.message.orEmpty(), "title")
    }

    // endregion
}
