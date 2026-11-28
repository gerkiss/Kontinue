package io.github.gerkiss.kontinue.core

import kotlin.test.Test
import kotlin.test.assertEquals

class PageExtTest {

    // region map

    @Test
    fun `given page with items, when mapped, then items are transformed, cursor and metadata are preserved`() {
        val page = Page(
            items = listOf(1, 2, 3),
            nextCursor = "cursor",
            metadata = PageMetadata(
                appliedSorts = emptyList(),
                addedSorts = emptyList(),
                removedSorts = emptyList(),
                ignoredSorts = emptyList(),
                duplicateSorts = emptyList()
            )
        )

        val result = page.map { "$it!" }

        assertEquals(listOf("1!", "2!", "3!"), result.items)
        assertEquals(page.nextCursor, result.nextCursor)
        assertEquals(page.metadata, result.metadata)
    }

    // endregion
}
