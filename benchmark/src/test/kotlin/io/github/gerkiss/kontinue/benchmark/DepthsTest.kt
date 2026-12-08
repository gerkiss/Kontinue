package io.github.gerkiss.kontinue.benchmark

import kotlin.test.Test
import kotlin.test.assertEquals

class DepthsTest {

    @Test
    fun `given shares of the table, when offsets read, then each starts at the page that share of the pages reaches`() {
        val depths = pages(2, 20, 60)

        val offsets = depths.offsets(rows = 100_000, pageSize = 20)

        assertEquals(listOf(2_000, 20_000, 60_000), offsets)
    }

    @Test
    fun `given a share of 100, when offsets read, then it starts at the last page`() {
        val depths = pages(100)

        val offsets = depths.offsets(rows = 100_000, pageSize = 20)

        assertEquals(listOf(99_980), offsets)
    }

    @Test
    fun `given a share that rounds down to the first page, when offsets read, then it starts at the second page`() {
        val depths = pages(1)

        val offsets = depths.offsets(rows = 1_000, pageSize = 20)

        assertEquals(listOf(20), offsets)
    }

    @Test
    fun `given two shares that reach the same page, when offsets read, then that page is timed once`() {
        val depths = pages(1, 2)

        val offsets = depths.offsets(rows = 1_000, pageSize = 20)

        assertEquals(listOf(20), offsets)
    }
}
