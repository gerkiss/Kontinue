package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorAnchor
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region anchors

fun assertAnchor(expected: SortCursorAnchor, actual: SortCursorAnchor?) {
    assertNotNull(actual, "Expected anchor '${expected.field}' to be present, but it was not found")
    assertEquals(expected.field, actual.field, "Anchor '${expected.field}' field mismatch")
    assertEquals(expected.direction, actual.direction, "Anchor '${expected.field}' direction mismatch")
    assertEquals(expected.value, actual.value, "Anchor '${expected.field}' value mismatch")
}

fun SortCursor.assertHasOnlyAnchors(vararg expected: SortCursorAnchor) {
    assertAnchorCount(expected.size)
    expected.forEach { assertAnchor(it, anchors.firstOrNull { anchor -> anchor.field == it.field }) }
}

fun SortCursor.assertHasOnlyAnchorsInOrder(vararg expected: SortCursorAnchor) {
    assertAnchorCount(expected.size)
    expected.forEachIndexed { index, anchor -> assertAnchorAt(index, anchor) }
}

fun SortCursor.assertAnchorAt(index: Int, anchor: SortCursorAnchor) {
    val actual = anchors.getOrNull(index)
    assertNotNull(actual, "Expected an anchor at index $index, but the cursor holds only ${anchors.size}")
    assertAnchor(anchor, actual)
}

fun SortCursor.assertAnchorCount(count: Int) =
    assertEquals(count, anchors.size, "Expected $count anchor(s), got ${anchors.size}")

// endregion

// region version

fun SortCursor.assertVersion(expected: Int) =
    assertEquals(expected, version, "Cursor version mismatch")

// endregion
