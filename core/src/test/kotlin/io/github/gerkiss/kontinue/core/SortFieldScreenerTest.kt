package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertDuplicatesCount
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyDuplicates
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyDuplicatesInOrder
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyIgnored
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlyIgnoredInOrder
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlySupported
import io.github.gerkiss.kontinue.core.helpers.assertHasOnlySupportedInOrder
import io.github.gerkiss.kontinue.core.helpers.assertHasSupported
import io.github.gerkiss.kontinue.core.helpers.assertIgnoredCount
import io.github.gerkiss.kontinue.core.helpers.assertSupportedCount
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import io.github.gerkiss.kontinue.core.helpers.sortField
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceStub
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class SortFieldScreenerTest {

    private val screener = DefaultSortFieldScreener

    private val registry = SortFieldRegistry(
        sortField<Int>(name = "id", table = "books"),
        sortField<String>(name = "name", table = "books"),
        sortField<Double>(
            reference = sortFieldReferenceStub(isNullable = true),
            name = "score",
            table = "books"
        )
    )

    private val otherRegistry = SortFieldRegistry(
        sortField<Int>(name = "id", table = "authors"),
        sortField<String>(name = "pen_name", table = "authors")
    )

    private fun screen(
        config: PaginationConfig,
        vararg sorts: SortSpec,
        registries: List<SortFieldRegistry> = listOf(registry)
    ) = screener.screen(config, registries, sorts.toList())

    // region name resolution

    @Test
    fun `given no sorts, when screened, then every list is empty`() {
        val result = screen(paginationConfig())

        result.assertSupportedCount(0)
        result.assertIgnoredCount(0)
        result.assertDuplicatesCount(0)
    }

    @Test
    fun `given a simple name, when screened, then it is qualified with the table it resolved to`() {
        val result = screen(paginationConfig(), sort("name"))

        result.assertHasSupported(sort("books.name"))
    }

    @Test
    fun `given an already qualified name, when screened, then it is left as it is`() {
        val result = screen(paginationConfig(), sort("books.name"))

        result.assertHasSupported(sort("books.name"))
    }

    @Test
    fun `given sorts naming registered fields, when screened, then all are supported in request order`() {
        val result = screen(paginationConfig(), sort("name"), sort("id"))

        result.assertHasOnlySupportedInOrder(sort("books.name"), sort("books.id"))
    }

    @Test
    fun `given two registries sharing a simple name, when screened, then the first registry wins`() {
        val registries = listOf(registry, otherRegistry)

        val result = screen(paginationConfig(), sort("id"), registries = registries)

        result.assertHasOnlySupported(sort("books.id"))
    }

    @Test
    fun `given two registries sharing a simple name and a qualified sort, when screened, then the named table wins`() {
        val registries = listOf(registry, otherRegistry)

        val result = screen(paginationConfig(), sort("authors.id"), registries = registries)

        result.assertHasOnlySupported(sort("authors.id"))
    }

    // endregion

    // region unregistered fields

    @Test
    fun `given an unregistered field and the IGNORE policy, when screened, then it is ignored and the rest is supported`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }

        val result = screen(config, sort("unknown"), sort("name"))

        result.assertHasOnlySupported(sort("books.name"))
        result.assertHasOnlyIgnored(sort("unknown"))
    }

    @Test
    fun `given several unregistered fields and the IGNORE policy, when screened, then ignored sorts keep request order`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.IGNORE }

        val result = screen(config, sort("unknown"), sort("name"), sort("other"))

        result.assertHasOnlyIgnoredInOrder(sort("unknown"), sort("other"))
    }

    @Test
    fun `given an unregistered field and the ERROR policy, when screened, then InvalidSortException is thrown`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }

        val exception = assertFailsWith<InvalidSortException> {
            screen(config, sort("unknown"))
        }

        assertContains(exception.message.orEmpty(), "unknown")
    }

    /**
     * Screening runs before the plan is made, so where an unregistered field sits among the
     * requested sorts cannot change whether the policy sees it.
     */
    @Test
    fun `given an unregistered field after a registered one and the ERROR policy, when screened, then InvalidSortException is thrown`() {
        val config = paginationConfig { unsupportedSortFieldPolicy = UnsupportedSortFieldPolicy.ERROR }

        val exception = assertFailsWith<InvalidSortException> {
            screen(config, sort("id"), sort("unknown"))
        }

        assertContains(exception.message.orEmpty(), "unknown")
    }

    // endregion

    // region nullable fields

    @Test
    fun `given a nullable field and the ERROR policy, when screened, then InvalidSortException is thrown`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ERROR }

        val exception = assertFailsWith<InvalidSortException> {
            screen(config, sort("score"))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "score")
        assertContains(message, "nullableSortFieldPolicy")
    }

    @Test
    fun `given a nullable field and the ALLOW policy, when screened, then it is supported`() {
        val config = paginationConfig { nullableSortFieldPolicy = NullableSortFieldPolicy.ALLOW }

        val result = screen(config, sort("score"))

        result.assertHasSupported(sort("books.score"))
    }

    // endregion

    // region duplicate fields

    @Test
    fun `given duplicate sort fields and the ERROR policy, when screened, then InvalidSortException is thrown`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.ERROR }

        val exception = assertFailsWith<InvalidSortException> {
            screen(config, sort("name"), sort("name", SortDirection.DESC))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "name")
        assertContains(message, "duplicateSortPolicy")
    }

    /**
     * The names reach the policy already resolved, so two spellings of one field are the same
     * duplicate as two identical spellings.
     */
    @Test
    fun `given the same field spelled simply and qualified with the ERROR policy, when screened, then InvalidSortException is thrown`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.ERROR }

        val exception = assertFailsWith<InvalidSortException> {
            screen(config, sort("name"), sort("books.name", SortDirection.DESC))
        }

        val message = exception.message.orEmpty()
        assertContains(message, "name")
        assertContains(message, "duplicateSortPolicy")
    }

    @Test
    fun `given duplicate sort fields and the FIRST_WINS policy, when screened, then first occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }

        val result = screen(config, sort("name"), sort("name", SortDirection.DESC))

        result.assertHasOnlySupported(sort("books.name"))
    }

    @Test
    fun `given duplicate sort fields and the FIRST_WINS policy, when screened, then the later occurrence is reported as a duplicate`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }

        val result = screen(config, sort("name"), sort("name", SortDirection.DESC))

        result.assertHasOnlyDuplicates(sort("books.name", SortDirection.DESC))
    }

    @Test
    fun `given duplicate sort fields and the LAST_WINS policy, when screened, then last occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.LAST_WINS }

        val result = screen(config, sort("name"), sort("name", SortDirection.DESC))

        result.assertHasOnlySupported(sort("books.name", SortDirection.DESC))
    }

    @Test
    fun `given several duplicate sort fields and the FIRST_WINS policy, when screened, then duplicate sorts keep request order`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }

        val result = screen(
            config,
            sort("name"),
            sort("id"),
            sort("name", SortDirection.DESC),
            sort("id", SortDirection.DESC)
        )

        result.assertHasOnlyDuplicatesInOrder(
            sort("books.name", SortDirection.DESC),
            sort("books.id", SortDirection.DESC)
        )
    }

    @Test
    fun `given several duplicate sort fields and the LAST_WINS policy, when screened, then duplicate sorts keep request order`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.LAST_WINS }

        val result = screen(
            config,
            sort("name"),
            sort("id"),
            sort("name", SortDirection.DESC),
            sort("id", SortDirection.DESC)
        )

        result.assertHasOnlyDuplicatesInOrder(sort("books.name"), sort("books.id"))
    }

    @Test
    fun `given duplicate sort fields and the LAST_WINS policy, when screened, then the earlier occurrence is reported as a duplicate`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.LAST_WINS }

        val result = screen(config, sort("name"), sort("name", SortDirection.DESC))

        result.assertHasOnlyDuplicates(sort("books.name"))
    }

    @Test
    fun `given no duplicate sort fields, when screened, then all sorts are kept regardless of policy`() {
        DuplicateSortPolicy.entries.forEach { policy ->
            val config = paginationConfig { duplicateSortPolicy = policy }

            val result = screen(config, sort("name"), sort("id", SortDirection.DESC))

            result.assertHasOnlySupported(
                sort("books.name"),
                sort("books.id", SortDirection.DESC)
            )
        }
    }

    @Test
    fun `given no duplicate sort fields, when screened, then no sorts are reported as duplicates`() {
        DuplicateSortPolicy.entries.forEach { policy ->
            val config = paginationConfig { duplicateSortPolicy = policy }

            val result = screen(config, sort("name"), sort("id"))

            result.assertDuplicatesCount(0)
        }
    }

    @Test
    fun `given the very same sort twice, when screened, then a single occurrence is kept`() {
        val config = paginationConfig { duplicateSortPolicy = DuplicateSortPolicy.FIRST_WINS }

        val result = screen(config, sort("name"), sort("name"))

        result.assertHasOnlySupported(sort("books.name"))
    }

    // endregion
}
