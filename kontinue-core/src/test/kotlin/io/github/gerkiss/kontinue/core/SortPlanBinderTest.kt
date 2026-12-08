package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertBoundCount
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyBoundInOrder
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.core.helpers.sortField
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class SortPlanBinderTest {

    private val binder = DefaultSortPlanBinder

    // region empty plan

    @Test
    fun `given no sorts, when bound, then the plan holds no fields`() {
        val registry = SortFieldRegistry(sortField<Int>(name = "id", table = "test_table"))

        val result = binder.bind(listOf(registry), emptyList())

        result.assertBoundCount(0)
    }

    // endregion

    // region registry lookup

    @Test
    fun `given a sort naming a field of the second registry, when bound, then that field is used`() {
        val registry1 = SortFieldRegistry(sortField<Int>(name = "id", table = "test_table"))
        val registry2 = SortFieldRegistry(sortField<String>(name = "name", table = "test_table"))
        val sort = sort("name")

        val result = binder.bind(listOf(registry1, registry2), listOf(sort))

        result.assertHasOnlyBoundInOrder(sort to registry2.fields[0])
    }

    @Test
    fun `given two registries with the same field name and a simple name sort, when bound, then the first registry wins`() {
        val registry1 = SortFieldRegistry(sortField<Int>(name = "id", table = "test_table"))
        val registry2 = SortFieldRegistry(sortField<Int>(name = "id", table = "another_test_table"))
        val sort = sort("id")

        val result = binder.bind(listOf(registry1, registry2), listOf(sort))

        result.assertHasOnlyBoundInOrder(sort to registry1.fields[0])
    }

    @Test
    fun `given two registries with the same field name and a qualified name sort, when bound, then the named table wins`() {
        val registry1 = SortFieldRegistry(sortField<Int>(name = "id", table = "test_table"))
        val registry2 = SortFieldRegistry(sortField<Int>(name = "id", table = "another_test_table"))
        val sort = sort("another_test_table.id")

        val result = binder.bind(listOf(registry1, registry2), listOf(sort))

        result.assertHasOnlyBoundInOrder(sort to registry2.fields[0])
    }

    @Test
    fun `given several sorts, when bound, then each keeps its own field and its place`() {
        val registry = SortFieldRegistry(
            sortField<Int>(name = "id", table = "test_table"),
            sortField<String>(name = "name", table = "test_table")
        )
        val sorts = listOf(
            sort("name", SortDirection.DESC),
            sort("id", SortDirection.ASC)
        )

        val result = binder.bind(listOf(registry), sorts)

        result.assertHasOnlyBoundInOrder(
            sorts[0] to registry.fields[1],
            sorts[1] to registry.fields[0]
        )
    }

    // endregion

    // region unscreened sorts

    /**
     * Every name reaching the binder has already been screened or comes from a tie-breaker, so an
     * unresolvable one is a mistake in the caller's pipeline and is reported rather than dropped.
     */
    @Test
    fun `given a sort naming an unregistered field, when bound, then IllegalStateException is thrown`() {
        val registry = SortFieldRegistry(sortField<Int>(name = "id", table = "test_table"))

        val exception = assertFailsWith<IllegalStateException> {
            binder.bind(listOf(registry), listOf(sort("unknown")))
        }

        assertContains(exception.message.orEmpty(), "unknown")
    }

    // endregion
}
