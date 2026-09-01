package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.core.stubs.SortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceResolverStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueMapper
import kotlin.test.Test
import kotlin.test.assertEquals

class SortCursorBuilderTest {

    private val builder = DefaultSortCursorBuilder
    private val config = paginationConfig()

    private fun boundPlan(
        normalizedSorts: List<SortSpec>,
        fields: List<BoundSortField<*>>,
        ignoredSorts: List<SortSpec> = emptyList()
    ) = BoundSortPlan(normalizedSorts = normalizedSorts, fields = fields, ignoredSorts = ignoredSorts)

    // region anchors

    @Test
    fun `given no normalized sorts, when built, then cursor has empty anchors`() {
        val plan = boundPlan(emptyList(), emptyList())
        val referenceResolver = sortFieldReferenceResolverStub()

        val cursor = builder.build(config, plan, referenceResolver)

        assertEquals(emptyList(), cursor.anchors)
    }

    @Test
    fun `given bound field with non-null encoded value, when built, then cursor has anchor with correct field, direction and encoded value`() {
        val sort = SortSpec("id", SortDirection.ASC, "50")
        val bound = BoundSortField(
            sort = sort,
            field = sortFieldStub(name = "id", valueMapper = toStringValueMapper { it.toInt() })
        )
        val plan = boundPlan(listOf(sort), listOf(bound))
        val referenceResolver = sortFieldReferenceResolverStub { onResolve = { 1 } }

        val cursor = builder.build(config, plan, referenceResolver)

        val expected = SortCursorAnchor(field = "id", direction = SortDirection.ASC, value = "1")
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given bound field with null encoded value, when built, then anchor value is null`() {
        val sort = SortSpec("score", SortDirection.DESC, "99")
        val bound = BoundSortField(
            sort = sort,
            field = sortFieldStub(
                reference = SortFieldReferenceStub(isNullable = true),
                name = "score",
                valueMapper = toStringValueMapper { it.toDouble() }
            )
        )
        val plan = boundPlan(listOf(sort), listOf(bound))
        val referenceResolver = sortFieldReferenceResolverStub { onResolve = { null } }

        val cursor = builder.build(config, plan, referenceResolver)

        val expected = SortCursorAnchor(field = "score", direction = SortDirection.DESC, value = null)
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given ignored sort (not bound to a field), when built, then anchor value is null`() {
        val ignoredSort = SortSpec("unknown", SortDirection.ASC, "99")
        val plan = boundPlan(listOf(ignoredSort), emptyList(), ignoredSorts = listOf(ignoredSort))
        val referenceResolver = sortFieldReferenceResolverStub()

        val cursor = builder.build(config, plan, referenceResolver)

        val expected = SortCursorAnchor(field = "unknown", direction = SortDirection.ASC, value = null)
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given two bound fields, when built, then cursor has two anchors in order`() {
        val sort1 = SortSpec("id", SortDirection.ASC, "50")
        val sort2 = SortSpec("name", SortDirection.DESC, "test")
        val idRef = SortFieldReferenceStub<Int>()
        val nameRef = SortFieldReferenceStub<String>()
        val bound1 = BoundSortField(
            sort = sort1,
            field = sortFieldStub(reference = idRef, name = "id", valueMapper = toStringValueMapper { it.toInt() })
        )
        val bound2 = BoundSortField(
            sort = sort2,
            field = sortFieldStub(reference = nameRef, name = "name", valueMapper = toStringValueMapper { it })
        )
        val plan = boundPlan(listOf(sort1, sort2), listOf(bound1, bound2))
        val referenceResolver = sortFieldReferenceResolverStub {
            onResolve = { ref ->
                when {
                    ref === idRef -> 1
                    ref === nameRef -> "foo"
                    else -> null
                }
            }
        }

        val cursor = builder.build(config, plan, referenceResolver)

        val expectedFirst = SortCursorAnchor(field = "id", direction = SortDirection.ASC, value = "1")
        val expectedSecond = SortCursorAnchor(field = "name", direction = SortDirection.DESC, value = "foo")
        assertEquals(2, cursor.anchors.size)
        assertEquals(expectedFirst, cursor.anchors[0])
        assertEquals(expectedSecond, cursor.anchors[1])
    }

    // endregion

    // region version

    @Test
    fun `given default config, when built, then cursor has version 1`() {
        val plan = boundPlan(emptyList(), emptyList())
        val referenceResolver = sortFieldReferenceResolverStub()

        val cursor = builder.build(config, plan, referenceResolver)

        assertEquals(1, cursor.version)
    }

    @Test
    fun `given config with custom cursor version, when built, then cursor is stamped with it`() {
        val plan = boundPlan(emptyList(), emptyList())
        val referenceResolver = sortFieldReferenceResolverStub()

        val cursor = builder.build(paginationConfig { cursorVersion = 7 }, plan, referenceResolver)

        assertEquals(7, cursor.version)
    }

    // endregion

    // region reference resolver delegation

    @Test
    fun `given bound field, when built, then reference resolver is called with the field reference`() {
        val sort = SortSpec("id", SortDirection.ASC, "50")
        val idRef = SortFieldReferenceStub<Int>()
        val bound = BoundSortField(
            sort = sort,
            field = sortFieldStub(reference = idRef, name = "id", valueMapper = toStringValueMapper { it.toInt() })
        )
        val plan = boundPlan(listOf(sort), listOf(bound))
        var capturedReference: SortFieldReference<*>? = null
        val referenceResolver = sortFieldReferenceResolverStub {
            onResolve = { ref -> capturedReference = ref; null }
        }

        builder.build(config, plan, referenceResolver)

        assertEquals(idRef, capturedReference)
    }

    // endregion
}
