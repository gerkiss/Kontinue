package io.github.gerkiss.kontinue.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The shape of the predicate, over a symbolic algebra rather than a framework's own one.
 *
 * `a>` reads "a is after the pivot", `a=` reads "a equals the pivot", and the parentheses are the
 * algebra's, so every assertion below is the exact tree the builder produced — including how it
 * nested and associated the terms, which is what a framework integration ends up rendering.
 */
class LexicographicPredicateBuilderTest {

    private object TextAlgebra : PredicateAlgebra<String> {
        override fun and(left: String, right: String): String = "($left AND $right)"
        override fun or(left: String, right: String): String = "($left OR $right)"
    }

    private class Component(
        private val name: String,
        private val ordersRows: Boolean = true
    ) : ComparableComponent<String> {
        override fun eq(): String = "$name="
        override fun after(): String? = if (ordersRows) "$name>" else null
    }

    private val builder = DefaultLexicographicPredicateBuilder(TextAlgebra)

    private fun build(vararg components: Component) = builder.build(components.toList())

    /** A component that can say "this row is after the pivot", which is the ordinary case. */
    private fun ordering(name: String) = Component(name)

    /**
     * A component that cannot, so it never gets a disjunct of its own and only ever appears as an
     * equality prefix of the terms that follow it.
     *
     * Concretely this is a column whose pivot value is null: nothing is strictly after null, so
     * there is no comparison to make on that axis. The rows are ordered by what comes after it.
     */
    private fun prefixOnly(name: String) = Component(name, ordersRows = false)

    // region no surviving term

    @Test
    fun `given no components, when built, then no predicate is produced`() {
        assertNull(build())
    }

    @Test
    fun `given a single prefix-only component, when built, then no predicate is produced`() {
        assertNull(build(prefixOnly("a")))
    }

    @Test
    fun `given two prefix-only components, when built, then no predicate is produced`() {
        assertNull(build(prefixOnly("a"), prefixOnly("b")))
    }

    @Test
    fun `given three prefix-only components, when built, then no predicate is produced`() {
        assertNull(build(prefixOnly("a"), prefixOnly("b"), prefixOnly("c")))
    }

    // endregion

    // region every component contributes

    @Test
    fun `given one component, when built, then the predicate is its after term alone`() {
        assertEquals("a>", build(ordering("a")))
    }

    @Test
    fun `given two components, when built, then the second term is prefixed by the first's equality`() {
        assertEquals("(a> OR (a= AND b>))", build(ordering("a"), ordering("b")))
    }

    @Test
    fun `given three components, when built, then each term is prefixed by every preceding equality`() {
        val predicate = build(ordering("a"), ordering("b"), ordering("c"))

        assertEquals("((a> OR (a= AND b>)) OR (a= AND (b= AND c>)))", predicate)
    }

    // endregion

    // region prefix-only components

    @Test
    fun `given a prefix-only first component, when built, then it contributes no term but still prefixes the next`() {
        assertEquals("(a= AND b>)", build(prefixOnly("a"), ordering("b")))
    }

    @Test
    fun `given a prefix-only last component, when built, then it contributes nothing at all`() {
        assertEquals("a>", build(ordering("a"), prefixOnly("b")))
    }

    @Test
    fun `given a prefix-only first of three, when built, then both remaining terms keep its equality prefix`() {
        val predicate = build(prefixOnly("a"), ordering("b"), ordering("c"))

        assertEquals("((a= AND b>) OR (a= AND (b= AND c>)))", predicate)
    }

    @Test
    fun `given a prefix-only middle of three, when built, then its equality still prefixes the last term`() {
        val predicate = build(ordering("a"), prefixOnly("b"), ordering("c"))

        assertEquals("(a> OR (a= AND (b= AND c>)))", predicate)
    }

    @Test
    fun `given a prefix-only last of three, when built, then the first two terms are unaffected`() {
        val predicate = build(ordering("a"), ordering("b"), prefixOnly("c"))

        assertEquals("(a> OR (a= AND b>))", predicate)
    }

    // endregion
}
