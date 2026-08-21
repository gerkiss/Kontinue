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
        requestedSorts: List<SortSpec> = emptyList(),
        cursor: SortCursor? = null
    ) = builder.build(config, tieBreaker, requestedSorts, cursor)

    // region Tie-breaker application

    @Test
    fun `given no sorts, when plan is built, then only tie-breaker is present`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(config = config, requestedSorts = emptyList())

        result.assertHasExactlyNormalized(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given sorts without tie-breaker, when plan is built, then tie-breaker is appended at the end`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, requestedSorts = listOf(sort("name", SortDirection.ASC)))

        result.assertNormalizedCount(2)
        result.assertNormalizedAt(0, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(1, sort("id", SortDirection.DESC))
    }

    @Test
    fun `given tie-breaker as last sort, when plan is built, then sorts are unchanged`() {
        val result = build(
            requestedSorts = listOf(sort("name", SortDirection.ASC), sort("id", SortDirection.ASC))
        )

        result.assertNormalizedCount(2)
        result.assertNormalizedAt(0, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(1, sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker in the middle of sorts, when plan is built, then sorts are truncated after tie-breaker`() {
        val result = build(
            requestedSorts = listOf(
                sort("name", SortDirection.ASC),
                sort("id", SortDirection.ASC),
                sort("title", SortDirection.ASC)
            )
        )

        result.assertNormalizedCount(2)
        result.assertNormalizedAt(0, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(1, sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker as only sort, when plan is built, then only tie-breaker is present`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, requestedSorts = listOf(sort("id", SortDirection.ASC)))

        result.assertHasExactlyNormalized(sort("id", SortDirection.ASC))
    }

    @Test
    fun `given tie-breaker with explicit direction, when plan is built, then that direction is used`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.ASC }

        val result = build(
            config = config,
            tieBreaker = listOf(TieBreakerField("id", SortDirection.DESC)),
            requestedSorts = listOf(sort("name", SortDirection.ASC))
        )

        result.assertNormalizedAt(1, sort("id", SortDirection.DESC))
    }

    // endregion

    // region Composite tie-breaker

    @Test
    fun `given composite tie-breaker and no sorts, when plan is built, then all components are present in order`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id")),
            requestedSorts = emptyList()
        )

        result.assertNormalizedCount(2)
        result.assertNormalizedAt(0, sort("org_id"))
        result.assertNormalizedAt(1, sort("user_id"))
    }

    @Test
    fun `given composite tie-breaker partially requested, when plan is built, then only missing components are appended`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id")),
            requestedSorts = listOf(sort("org_id", SortDirection.DESC), sort("name", SortDirection.ASC))
        )

        result.assertNormalizedCount(3)
        result.assertNormalizedAt(0, sort("org_id", SortDirection.DESC))
        result.assertNormalizedAt(1, sort("name", SortDirection.ASC))
        result.assertNormalizedAt(2, sort("user_id", SortDirection.ASC))
    }

    @Test
    fun `given composite tie-breaker fully requested with trailing sorts, when plan is built, then trailing sorts are truncated`() {
        val result = build(
            tieBreaker = listOf(TieBreakerField("org_id"), TieBreakerField("user_id")),
            requestedSorts = listOf(sort("org_id"), sort("user_id"), sort("name"))
        )

        result.assertHasExactlyNormalized(sort("org_id"), sort("user_id"))
    }

    @Test
    fun `given empty tie-breaker, when plan is built, then sorts are left untouched`() {
        val result = build(tieBreaker = emptyList(), requestedSorts = listOf(sort("name")))

        result.assertHasExactlyNormalized(sort("name"))
    }

    // endregion

    // region removedSorts / addedSorts

    @Test
    fun `given tie-breaker not in requested sorts, when plan is built, then tie-breaker appears in added sorts`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = build(config = config, requestedSorts = listOf(sort("name", SortDirection.ASC)))

        result.assertHasExactlyAdded(sort("id", SortDirection.DESC))
        result.assertRemovedIsEmpty()
    }

    @Test
    fun `given tie-breaker in middle and trailing sorts exist, when plan is built, then trailing sorts appear in removed sorts`() {
        val result = build(
            requestedSorts = listOf(
                sort("name", SortDirection.ASC),
                sort("id", SortDirection.ASC),
                sort("title", SortDirection.ASC)
            )
        )

        result.assertHasExactlyRemoved(sort("title", SortDirection.ASC))
        result.assertAddedIsEmpty()
    }

    @Test
    fun `given sorts unchanged by the tie-breaker, when plan is built, then no sorts are added or removed`() {
        val result = build(
            requestedSorts = listOf(sort("name", SortDirection.ASC), sort("id", SortDirection.ASC))
        )

        result.assertAddedIsEmpty()
        result.assertRemovedIsEmpty()
    }

    // endregion

    // region Cursor binding

    @Test
    fun `given null cursor, when plan is built, then no pivot values are applied`() {
        val result = build(requestedSorts = listOf(sort("name", SortDirection.ASC)), cursor = null)

        result.assertHasNormalized(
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

        val result = build(requestedSorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)

        result.assertHasNormalized(
            sort("name", SortDirection.ASC, pivotValue = "Alice"),
            sort("id", SortDirection.ASC, pivotValue = "42")
        )
    }

    @Test
    fun `given cursor with null anchor value, when plan is built, then null pivot value is set`() {
        val cursor = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = null),
                anchor("id", SortDirection.ASC, value = null)
            )
        )

        val result = build(requestedSorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)

        result.assertHasNormalized(
            sort("name", SortDirection.ASC, pivotValue = null),
            sort("id", SortDirection.ASC, pivotValue = null)
        )
    }

    @Test
    fun `given cursor missing an anchor for a sort field, when plan is built, then throws`() {
        val cursor = SortCursor(anchors = listOf(anchor("id", SortDirection.ASC, value = "42")))

        assertFailsWith<InvalidCursorException> {
            build(requestedSorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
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
            build(requestedSorts = emptyList(), cursor = cursor)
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
            build(requestedSorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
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
            build(requestedSorts = listOf(sort("name", SortDirection.ASC)), cursor = cursor)
        }
    }

    // endregion
}
