package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.stubs.SortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldStub
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class SortFieldScreenerTest {

    private val screener = DefaultSortFieldScreener

    private val registry = SortFieldRegistry(
        sortFieldStub<Int>(name = "id", table = "test_table"),
        sortFieldStub<String>(name = "name", table = "test_table"),
        sortFieldStub<Double>(
            reference = SortFieldReferenceStub(isNullable = true),
            name = "score",
            table = "test_table"
        )
    )

    private fun screen(config: PaginationConfig, vararg sorts: SortSpec) =
        screener.screen(config, listOf(registry), sorts.toList())

    private fun sort(field: String) = SortSpec(field, SortDirection.ASC)

    // region registered fields

    @Test
    fun `given no sorts, when screened, then nothing is supported and nothing is ignored`() {
        val result = screen(paginationConfig())

        assertEquals(emptyList(), result.supported)
        assertEquals(emptyList(), result.ignored)
    }

    @Test
    fun `given sorts naming registered fields, when screened, then all are supported in request order`() {
        val result = screen(paginationConfig(), sort("name"), sort("id"))

        assertEquals(listOf(sort("name"), sort("id")), result.supported)
        assertEquals(emptyList(), result.ignored)
    }

    // endregion

    // region unregistered fields

    @Test
    fun `given an unregistered field and the IGNORE policy, when screened, then it is ignored and the rest is supported`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }

        val result = screen(config, sort("unknown"), sort("name"))

        assertEquals(listOf(sort("name")), result.supported)
        assertEquals(listOf(sort("unknown")), result.ignored)
    }

    @Test
    fun `given several unregistered fields and the IGNORE policy, when screened, then ignored sorts keep request order`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }

        val result = screen(config, sort("unknown"), sort("name"), sort("other"))

        assertEquals(listOf(sort("unknown"), sort("other")), result.ignored)
    }

    @Test
    fun `given an unregistered field and the ERROR policy, when screened, then InvalidSortException names it`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }

        val failure = assertFailsWith<InvalidSortException> {
            screen(config, sort("unknown"))
        }

        assertEquals("Unsupported sort field: 'unknown'", failure.message)
    }

    /**
     * Screening runs before the plan is made, so where an unregistered field sits among the
     * requested sorts cannot change whether the policy sees it.
     */
    @Test
    fun `given an unregistered field after a registered one and the ERROR policy, when screened, then it still throws`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }

        assertFailsWith<InvalidSortException> {
            screen(config, sort("id"), sort("unknown"))
        }
    }

    // endregion

    // region nullable fields

    @Test
    fun `given a nullable field and the ERROR policy, when screened, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }

        assertFailsWith<InvalidSortException> {
            screen(config, sort("score"))
        }
    }

    @Test
    fun `given a nullable field and the ALLOW policy, when screened, then it is supported`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW }

        val result = screen(config, sort("score"))

        assertEquals(listOf(sort("score")), result.supported)
    }

    // endregion
}
