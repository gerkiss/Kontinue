package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyBoundInOrder
import io.github.gerkiss.kontinue.core.helpers.boundPlan
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.core.helpers.sortField
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueCodec
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class FastBoundPlanTest {

    private val statusField = sortField(
        name = "status",
        valueCodec = toStringValueCodec(String::toString)
    )

    private val scoreField = sortField(
        reference = sortFieldReferenceStub(isNullable = true),
        name = "score",
        valueCodec = toStringValueCodec(String::toDouble)
    )

    private val idField = sortField(
        name = "id",
        valueCodec = toStringValueCodec(String::toInt)
    )

    // region fields the bound covers

    @Test
    fun `given no fields, when bounded, then there is no bound`() {
        val bound = FastBoundPlan.over(boundPlan(), NullSortOrder.NULLS_LAST)

        assertNull(bound)
    }

    @Test
    fun `given two fields in one direction, when bounded, then the bound covers both`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = statusField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(status, id), NullSortOrder.NULLS_LAST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status, id)
    }

    @Test
    fun `given two fields in different directions, when bounded, then the bound covers only the first`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.DESC, pivotValue = "B"),
            field = statusField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(status, id), NullSortOrder.NULLS_LAST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    @Test
    fun `given a field in another direction between two fields in one direction, when bounded, then the bound stops before it`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = statusField
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.DESC, pivotValue = "3.14"),
            field = scoreField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(status, score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    @Test
    fun `given a nullable first field with non-null pivot and NULLS_FIRST, when bounded, then the bound covers both`() {
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = scoreField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(score, id)
    }

    @Test
    fun `given a nullable first field with null pivot and NULLS_FIRST, when bounded, then there is no bound`() {
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = null),
            field = scoreField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(score, id), NullSortOrder.NULLS_FIRST)

        assertNull(bound)
    }

    @Test
    fun `given a nullable first field with non-null pivot and NULLS_LAST, when bounded, then there is no bound`() {
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = scoreField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(score, id), NullSortOrder.NULLS_LAST)

        assertNull(bound)
    }

    @Test
    fun `given a nullable second field with non-null pivot and NULLS_FIRST, when bounded, then the bound covers all three`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = statusField
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = scoreField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(status, score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status, score, id)
    }

    @Test
    fun `given a nullable second field with null pivot and NULLS_FIRST, when bounded, then the bound stops before it`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = statusField
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = null),
            field = scoreField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(status, score, id), NullSortOrder.NULLS_FIRST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    @Test
    fun `given a nullable second field with non-null pivot and NULLS_LAST, when bounded, then the bound stops before it`() {
        val status = BoundSortField(
            sort = sort("status", SortDirection.ASC, pivotValue = "B"),
            field = statusField
        )
        val score = BoundSortField(
            sort = sort("score", SortDirection.ASC, pivotValue = "3.14"),
            field = scoreField
        )
        val id = BoundSortField(
            sort = sort("id", SortDirection.ASC, pivotValue = "7"),
            field = idField
        )

        val bound = FastBoundPlan.over(boundPlan(status, score, id), NullSortOrder.NULLS_LAST)

        val covered = assertNotNull(bound).fields
        covered.assertHasOnlyBoundInOrder(status)
    }

    // endregion
}
