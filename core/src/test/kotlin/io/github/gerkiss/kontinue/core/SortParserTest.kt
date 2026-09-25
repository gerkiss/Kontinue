package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertHasExactlySorts
import io.github.gerkiss.kontinue.core.helpers.assertHasSorts
import io.github.gerkiss.kontinue.core.helpers.assertSortAt
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.helpers.sort
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertFailsWith

class SortParserTest {

    private val parser = DefaultSortParser

    private fun parse(vararg rawSorts: String, config: PaginationConfig = paginationConfig()) =
        parser.parse(config, rawSorts.toList())

    // region direction

    @Test
    fun `given sort with explicit ascending direction, when parsed, then the ascending direction is used`() {
        val result = parse("name,asc")

        result.assertHasSorts(sort("name", SortDirection.ASC))
    }

    @Test
    fun `given sort with explicit descending direction, when parsed, then the descending direction is used`() {
        val result = parse("name,desc")

        result.assertHasSorts(sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sort directions that differ only in case, when parsed, then each is read as the same direction`() {
        val upper = parse("name,DESC")
        val mixed = parse("name,DeSc")

        upper.assertHasSorts(sort("name", SortDirection.DESC))
        mixed.assertHasSorts(sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sort with no direction, when parsed, then configured default direction is applied`() {
        val config = paginationConfig { defaultSortDirection = SortDirection.DESC }

        val result = parse("name", config = config)

        result.assertHasSorts(sort("name", SortDirection.DESC))
    }

    @Test
    fun `given sort with invalid direction, when parsed, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> { parse("name,up") }

        assertContains(exception.message.orEmpty(), "up")
    }

    // endregion

    // region malformed values

    @Test
    fun `given blank sort entry, when parsed, then entry is ignored`() {
        val result = parse("  ", "name,asc")

        result.assertHasExactlySorts(sort("name", SortDirection.ASC))
    }

    @Test
    fun `given sort with empty field name, when parsed, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> { parse(",asc") }

        assertContains(exception.message.orEmpty(), ",asc")
    }

    @Test
    fun `given sort with blank field name and a direction, when parsed, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> { parse("  ,desc") }

        assertContains(exception.message.orEmpty(), ",desc")
    }

    @Test
    fun `given sort with more parts than field and direction, when parsed, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> { parse("name,asc,desc") }

        assertContains(exception.message.orEmpty(), "name,asc,desc")
    }

    @Test
    fun `given sort with a separator but no direction, when parsed, then InvalidSortException is thrown`() {
        val exception = assertFailsWith<InvalidSortException> { parse("name,") }

        val message = exception.message.orEmpty()
        assertContains(message, "asc")
        assertContains(message, "desc")
    }

    // endregion

    // region several sorts

    @Test
    fun `given several sorts with different directions, when parsed, then each keeps its field, direction and place`() {
        val result = parse("name,asc", "title,desc", "score,asc")

        result.assertSortAt(0, sort("name", SortDirection.ASC))
        result.assertSortAt(1, sort("title", SortDirection.DESC))
        result.assertSortAt(2, sort("score", SortDirection.ASC))
    }

    // endregion
}
