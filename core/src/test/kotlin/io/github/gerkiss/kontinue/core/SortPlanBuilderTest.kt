package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.*
import kotlin.test.Test
import kotlin.test.assertFailsWith

class SortPlanBuilderTest {

    private val builder = DefaultSortPlanBuilder

    private fun sort(field: String, direction: SortDirection = SortDirection.ASC, pivotValue: String? = null) =
        SortSpec(field = field, direction = direction, pivotValue = pivotValue)

    private fun anchor(field: String, direction: SortDirection = SortDirection.ASC, value: String? = null) =
        SortCursorAnchor(field = field, direction = direction, value = value)

    private fun build(
        config: PaginationConfig = paginationConfig(),
        tieBreaker: List<TieBreakerField> = listOf(TieBreakerField("id")),
        sorts: List<SortSpec> = emptyList(),
        cursor: SortCursor? = null
    ) = builder.build(config, tieBreaker, sorts, cursor)

    // region Tie-breaker application

    @Test
    fun `given no sorts, when plan is built, then only tie-breaker is present`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(config = config, sorts = emptyList())

        result.assertHasExactlyApplied(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given sorts without tie-breaker, when plan is built, then tie-breaker is appended at the end`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("name", SortDirection.ASC)))

        result.assertAppliedCount(2)
        result.assertAppliedAt(0, sort("name", SortDirection.ASC))
        result.assertAppliedAt(1, sort("id", SortDirection.DESC))
    }

    @Test
    fun `given tie-breaker as last sort, when plan is built, then sorts are unchanged`() {
        val result = build(
            sorts = listOf(sort("name", SortDirection.ASC), sort("id", SortDirection.ASC))
        )

        result.assertAppliedCount(2)
        result.assertAppliedAt(0, sort("name", SortDirection.ASC))
        result.assertAppliedAt(1, sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker in the middle of sorts, when plan is built, then sorts are truncated after tie-breaker`() {
        val result = build(
            sorts = listOf(
                sort("name", SortDirection.ASC),
                sort("id", SortDirection.ASC),
                sort("title", SortDirection.ASC)
            )
        )

        result.assertAppliedCount(2)
        result.assertAppliedAt(0, sort("name", SortDirection.ASC))
        result.assertAppliedAt(1, sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker as only sort, when plan is built, then only tie-breaker is present`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("id", SortDirection.ASC)))

        result.assertHasExactlyApplied(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker with explicit direction, when plan is built, then that direction is used`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("id", SortDirection.DESC)),
            sorts = listOf(sort("name", SortDirection.ASC))
        )

        result.assertAppliedAt(1, sort("id", SortDirection.DESC))
    }

    // endregion

    // region Composite tie-breaker

    @Test
    fun `given composite tie-breaker and no sorts, when plan is built, then all components are present in order`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id")),
            sorts = emptyList()
        )

        result.assertAppliedCount(2)
        result.assertAppliedAt(0, sort("org_id"))
        result.assertAppliedAt(1, sort("user_id"))
    }

    @Test
    fun `given composite tie-breaker partially requested, when plan is built, then only missing components are appended`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id")),
            sorts = listOf(sort("org_id", SortDirection.DESC), sort("name", SortDirection.ASC))
        )

        result.assertAppliedCount(3)
        result.assertAppliedAt(0, sort("org_id", SortDirection.DESC))
        result.assertAppliedAt(1, sort("name", SortDirection.ASC))
        result.assertAppliedAt(2, sort("user_id", SortDirection.ASC))
    }

    @Test
    fun `given composite tie-breaker fully requested with trailing sorts, when plan is built, then trailing sorts are truncated`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id")),
            sorts = listOf(sort("org_id"), sort("user_id"), sort("name"))
        )

        result.assertHasExactlyApplied(sort("org_id"), sort("user_id"))
    }

    @Test
    fun `given empty tie-breaker, when plan is built, then sorts are left untouched`() {
        val result = build(tieBreaker = emptyList(), sorts = listOf(sort("name")))

        result.assertHasExactlyApplied(sort("name"))
    }

    // endregion

    // region removedSorts / addedSorts

    @Test
    fun `given tie-breaker not in requested sorts, when plan is built, then tie-breaker appears in added sorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, sorts = listOf(sort("name", SortDirection.ASC)))

        result.assertHasExactlyAdded(sort("id", SortDirection.DESC))
        result.assertRemovedIsEmpty()
    }

    @Test
    fun `given tie-breaker in middle and trailing sorts exist, when plan is built, then trailing sorts appear in removed sorts`() {
        val result = build(
            sorts = listOf(
                sort("name", SortDirection.ASC),
                sort("id", SortDirection.ASC),
                sort("title", SortDirection.ASC)
            )
        )

        result.assertHasExactlyRemoved(sort("title", SortDirection.ASC))
        result.assertAddedIsEmpty()
    }

    @Test
    fun `given composite tie-breaker and no sorts, when plan is built, then added sorts keep tie-breaker order`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id")),
            sorts = emptyList()
        )

        result.assertAddedCount(2)
        result.assertAddedAt(0, sort("org_id"))
        result.assertAddedAt(1, sort("user_id"))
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

        result.assertRemovedCount(2)
        result.assertRemovedAt(0, sort("title", SortDirection.ASC))
        result.assertRemovedAt(1, sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sorts unchanged by the tie-breaker, when plan is built, then no sorts are added or removed`() {
        val result = build(
            sorts = listOf(sort("name", SortDirection.ASC), sort("id", SortDirection.ASC))
        )

        result.assertAddedIsEmpty()
        result.assertRemovedIsEmpty()
    }

    // endregion

    // region Cursor binding

    @Test
    fun `given null cursor, when plan is built, then no pivot values are applied`() {
        val result = build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = null)

        result.assertHasApplied(
            sort("name", SortDirection.ASC, pivotValue = null),
            sort("id", SortDirection.ASC, pivotValue = null)
        )
    }

    @Test
    fun `given cursor matching all sorts, when plan is built, then pivot values are set on each sort`() {
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = "Alice"),
                anchor("id", SortDirection.ASC, value = "42")
            )
        )

        val result = build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)

        result.assertHasApplied(
            sort("name", SortDirection.ASC, pivotValue = "Alice"),
            sort("id", SortDirection.ASC, pivotValue = "42")
        )
    }

    @Test
    fun `given cursor and a tie-breaker not in requested sorts, when plan is built, then the added sort carries its pivot value`() {
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = "Alice"),
                anchor("id", SortDirection.ASC, value = "42")
            )
        )

        val result = build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)

        result.assertHasExactlyAdded(sort("id", SortDirection.ASC, pivotValue = "42"))
    }

    @Test
    fun `given cursor with null anchor value, when plan is built, then null pivot value is set`() {
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = null),
                anchor("id", SortDirection.ASC, value = null)
            )
        )

        val result = build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)

        result.assertHasApplied(
            sort("name", SortDirection.ASC, pivotValue = null),
            sort("id", SortDirection.ASC, pivotValue = null)
        )
    }

    @Test
    fun `given cursor missing an anchor for a sort field, when plan is built, then throws`() {
        val cursor = SortCursor(anchors = listOf(anchor("id", SortDirection.ASC, value = "42")))

        assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
        }
    }

    @Test
    fun `given cursor with an anchor for a sort that is no longer requested, when plan is built, then throws`() {
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = "Alice"),
                anchor("id", SortDirection.ASC, value = "42")
            )
        )

        assertFailsWith<InvalidCursorException> {
            build(sorts = emptyList(), cursor = cursor)
        }
    }

    @Test
    fun `given cursor with the same sorts in a different order, when plan is built, then throws`() {
        val cursor = SortCursor(
            anchors = listOf(
                anchor("id", SortDirection.ASC, value = "42"),
                anchor("name", SortDirection.ASC, value = "Alice")
            )
        )

        assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
        }
    }

    @Test
    fun `given cursor with mismatched direction for a sort field, when plan is built, then throws`() {
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.DESC, value = "Alice"),
                anchor("id", SortDirection.ASC, value = "42")
            )
        )

        assertFailsWith<InvalidCursorException> {
            build(sorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
        }
    }

    // endregion
}
