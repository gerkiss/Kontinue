package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.exposed.NullFlagSpec
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

/**
 * Exposed compares a rendered expression, not a tree, so an expression built from a column — a
 * `CASE WHEN`, say — needs a dialect even to be compared for equality. Call this from inside
 * [withDatabaseContext] unless both specs carry plain literals.
 */
internal fun assertNullFlagSpec(expected: NullFlagSpec, actual: NullFlagSpec?) {
    assertNotNull(actual, "Expected a null flag spec, but it was not found")
    assertEquals(expected.expression, actual.expression, "Null flag expression mismatch")
    assertEquals(expected.direction, actual.direction, "Null flag direction mismatch")
    assertEquals(expected.pivotExpression, actual.pivotExpression, "Null flag pivot expression mismatch")
}
