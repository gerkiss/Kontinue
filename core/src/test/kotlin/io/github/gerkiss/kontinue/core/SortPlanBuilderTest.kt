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
    fun `given no sorts, when plan is built, then only tie-breaker is present`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(config = config, sorts = emptyList())

        result.assertHasOnlyApplied(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given sorts without tie-breaker, when plan is built, then tie-breaker is appended at the end`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("name", SortDirection.ASC)))

        result.assertHasOnlyAppliedInOrder(sort("name", SortDirection.ASC), sort("id", SortDirection.DESC))
    }

    @Test
    fun `given tie-breaker as last sort, when plan is built, then sorts are unchanged`() {
        val result = build(
            sorts = listOf(sort("name"), sort("id"))
        )

        result.assertHasOnlyAppliedInOrder(sort("name"), sort("id"))
    }

    @Test
    fun `given tie-breaker in the middle of sorts, when plan is built, then sorts are truncated after tie-breaker`() {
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
    fun `given tie-breaker as only sort, when plan is built, then only tie-breaker is present`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("id", SortDirection.ASC)))

        result.assertHasOnlyApplied(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker with explicit direction, when plan is built, then that direction is used`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("id", SortDirection.DESC)),
            sorts = listOf(sort("name", SortDirection.ASC))
        )

        result.assertHasApplied(sort("id", SortDirection.DESC))
    }

    // endregion

    // region composite tie-breaker

    @Test
    fun `given composite tie-breaker and no sorts, when plan is built, then all components are present in order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = emptyList()
        )

        result.assertHasOnlyAppliedInOrder(sort("user_id"), sort("org_id"))
    }

    @Test
    fun `given composite tie-breaker partially requested, when plan is built, then only missing components are appended`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = listOf(sort("org_id", SortDirection.DESC), sort("name", SortDirection.ASC))
        )

        result.assertHasOnlyAppliedInOrder(
            sort("org_id", SortDirection.DESC),
            sort("name", SortDirection.ASC),
            sort("user_id", SortDirection.ASC)
        )
    }

    @Test
    fun `given composite tie-breaker fully requested with trailing sorts, when plan is built, then trailing sorts are truncated`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = listOf(sort("org_id"), sort("user_id"), sort("name"))
        )

        result.assertHasOnlyAppliedInOrder(sort("org_id"), sort("user_id"))
    }

    @Test
    fun `given empty tie-breaker, when plan is built, then sorts are left untouched`() {
        val result = build(tieBreaker = emptyList(), sorts = listOf(sort("name")))

        result.assertHasOnlyApplied(sort("name"))
    }

    // endregion

    // region removed and added sorts

    @Test
    fun `given tie-breaker not in requested sorts, when plan is built, then tie-breaker appears in added sorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("name", SortDirection.ASC)))

        result.assertHasAdded(sort("id", SortDirection.DESC))
        result.assertRemovedCount(0)
    }

    @Test
    fun `given tie-breaker in middle and trailing sorts exist, when plan is built, then trailing sorts appear in removed sorts`() {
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
    fun `given composite tie-breaker and no sorts, when plan is built, then added sorts keep tie-breaker order`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("user_id"), TieBreakerField("org_id")),
            sorts = emptyList()
        )

        result.assertHasOnlyAddedInOrder(sort("user_id"), sort("org_id"))
    }

    @Test
    fun `given several sorts after the tie-breaker, when plan is built, then removed sorts keep request order`() {
        val result = build(
            sorts = listOf(
                sort("id", SortDirection.ASC),
                sort("title", SortDirection.ASC),
                sort("name", SortDirection.DESC)
            )
        )

        result.assertHasOnlyRemovedInOrder(sort("title", SortDirection.ASC), sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sorts unchanged by the tie-breaker, when plan is built, then no sorts are added or removed`() {
        val result = build(
            sorts = listOf(sort("name"), sort("id"))
        )

        result.assertAddedCount(0)
        result.assertRemovedCount(0)
    }

    // endregion

    // region cursor binding

    @Test
    fun `given null cursor, when plan is built, then no pivot values are applied`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(config = config, sorts = listOf(sort("name")), cursor = null)

        result.assertHasApplied(
            sort("name", pivotValue = null),
            sort("id", pivotValue = null)
        )
    }

    @Test
    fun `given cursor matching all sorts, when plan is built, then pivot values are set on each sort`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val cursor = cursor(
            anchor("name", value = "Alice"),
            anchor("id", value = "42")
        )

        val result = build(config = config, sorts = listOf(sort("name")), cursor = cursor)

        result.assertHasApplied(
            sort("name", pivotValue = "Alice"),
            sort("id", pivotValue = "42")
        )
    }

    @Test
    fun `given cursor and a tie-breaker not in requested sorts, when plan is built, then the added sort carries its pivot value`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val cursor = cursor(
            anchor("name", value = "Alice"),
            anchor("id", value = "42")
        )

        val result = build(config = config, sorts = listOf(sort("name")), cursor = cursor)

        result.assertHasAdded(sort("id", pivotValue = "42"))
    }

    @Test
    fun `given cursor with null anchor value, when plan is built, then null pivot value is set`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }
        val cursor = cursor(
            anchor("name", value = null),
            anchor("id", value = null)
        )

        val result = build(config = config, sorts = listOf(sort("name")), cursor = cursor)

        result.assertHasApplied(
            sort("name", pivotValue = null),
            sort("id", pivotValue = null)
        )
    }

    @Test
    fun `given cursor missing an anchor for a sort field, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(anchor("id", value = "42"))

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name")), cursor = cursor)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "name")
        assertContains(message, "id")
    }

    @Test
    fun `given cursor with an anchor for a sort that is no longer requested, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(
            anchor("name", value = "Alice"),
            anchor("id", value = "42")
        )

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = emptyList(), cursor = cursor)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "name")
        assertContains(message, "id")
    }

    @Test
    fun `given cursor with the same sorts in a different order, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(
            anchor("id", value = "42"),
            anchor("name", value = "Alice")
        )

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name")), cursor = cursor)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "name")
        assertContains(message, "id")
    }

    @Test
    fun `given cursor with mismatched direction for a sort field, when plan is built, then InvalidCursorException is thrown`() {
        val cursor = cursor(
            anchor("name", SortDirection.DESC, value = "Alice"),
            anchor("id", SortDirection.ASC, value = "42")
        )

        val exception = assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
        }

        val message = exception.message.orEmpty()
        assertContains(message, "desc")
        assertContains(message, "asc")
    }

    // endregion
}
