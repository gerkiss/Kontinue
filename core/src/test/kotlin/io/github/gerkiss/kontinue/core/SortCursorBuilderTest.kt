package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.stubs.SortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceResolverStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueMapper
import kotlin.test.Test
import kotlin.test.assertEquals

class SortCursorBuilderTest {

    private val builder = DefaultSortCursorBuilder

    // region anchors

    @Test
    fun `given no normalized sorts, when built, then cursor has empty anchors`() {
        val lookup = SortFieldLookup(emptyList(), emptyList())
        val referenceResolver = sortFieldReferenceResolverStub()

        val cursor = builder.build(lookup, referenceResolver)

        assertEquals(emptyList(), cursor.anchors)
    }

    @Test
    fun `given resolved field with non-null encoded value, when built, then cursor has anchor with correct field, direction and encoded value`() {
        val sort = SortSpec("id", SortDirection.ASC, "50")
        val resolved = ResolvedSortField(
            sort = sort,
            field = sortFieldStub(name = "id", valueMapper = toStringValueMapper { it.toInt() })
        )
        val lookup = SortFieldLookup(listOf(sort), listOf(resolved))
        val referenceResolver = sortFieldReferenceResolverStub { onResolve = { 1 } }

        val cursor = builder.build(lookup, referenceResolver)

        val expected = SortCursorAnchor(field = "id", direction = SortDirection.ASC, value = "1")
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given resolved field with null encoded value, when built, then anchor value is null`() {
        val sort = SortSpec("score", SortDirection.DESC, "99")
        val resolved = ResolvedSortField(
            sort = sort,
            field = sortFieldStub(
                reference = SortFieldReferenceStub(isNullable = true),
                name = "score",
                valueMapper = toStringValueMapper { it.toDouble() }
            )
        )
        val lookup = SortFieldLookup(listOf(sort), listOf(resolved))
        val referenceResolver = sortFieldReferenceResolverStub { onResolve = { null } }

        val cursor = builder.build(lookup, referenceResolver)

        val expected = SortCursorAnchor(field = "score", direction = SortDirection.DESC, value = null)
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given ignored sort (not in resolvedFields), when built, then anchor value is null`() {
        val ignoredSort = SortSpec("unknown", SortDirection.ASC, "99")
        val lookup = SortFieldLookup(listOf(ignoredSort), emptyList())
        val referenceResolver = sortFieldReferenceResolverStub()

        val cursor = builder.build(lookup, referenceResolver)

        val expected = SortCursorAnchor(field = "unknown", direction = SortDirection.ASC, value = null)
        assertEquals(1, cursor.anchors.size)
        assertEquals(expected, cursor.anchors[0])
    }

    @Test
    fun `given two resolved fields, when built, then cursor has two anchors in order`() {
        val sort1 = SortSpec("id", SortDirection.ASC, "50")
        val sort2 = SortSpec("name", SortDirection.DESC, "test")
        val idRef = SortFieldReferenceStub<Int>()
        val nameRef = SortFieldReferenceStub<String>()
        val resolved1 = ResolvedSortField(
            sort = sort1,
            field = sortFieldStub(reference = idRef, name = "id", valueMapper = toStringValueMapper { it.toInt() })
        )
        val resolved2 = ResolvedSortField(
            sort = sort2,
            field = sortFieldStub(reference = nameRef, name = "name", valueMapper = toStringValueMapper { it })
        )
        val lookup = SortFieldLookup(listOf(sort1, sort2), listOf(resolved1, resolved2))
        val referenceResolver = sortFieldReferenceResolverStub {
            onResolve = { ref ->
                when {
                    ref === idRef -> 1
                    ref === nameRef -> "foo"
                    else -> null
                }
            }
        }

        val cursor = builder.build(lookup, referenceResolver)

        val expectedFirst = SortCursorAnchor(field = "id", direction = SortDirection.ASC, value = "1")
        val expectedSecond = SortCursorAnchor(field = "name", direction = SortDirection.DESC, value = "foo")
        assertEquals(2, cursor.anchors.size)
        assertEquals(expectedFirst, cursor.anchors[0])
        assertEquals(expectedSecond, cursor.anchors[1])
    }

    // endregion

    // region version

    @Test
    fun `given any sorts, when built, then cursor has default version`() {
        val sort = SortSpec("id", SortDirection.ASC, "50")
        val resolved = ResolvedSortField(
            sort = sort,
            field = sortFieldStub(name = "id", valueMapper = toStringValueMapper { it.toInt() })
        )
        val lookup = SortFieldLookup(listOf(sort), listOf(resolved))
        val referenceResolver = sortFieldReferenceResolverStub { onResolve = { 1 } }

        val cursor = builder.build(lookup, referenceResolver)

        assertEquals(1, cursor.version)
    }

    // endregion

    // region reference resolver delegation

    @Test
    fun `given resolved field, when built, then reference resolver is called with the field reference`() {
        val sort = SortSpec("id", SortDirection.ASC, "50")
        val idRef = SortFieldReferenceStub<Int>()
        val resolved = ResolvedSortField(
            sort = sort,
            field = sortFieldStub(reference = idRef, name = "id", valueMapper = toStringValueMapper { it.toInt() })
        )
        val lookup = SortFieldLookup(listOf(sort), listOf(resolved))
        var capturedReference: SortFieldReference<*>? = null
        val referenceResolver = sortFieldReferenceResolverStub {
            onResolve = { ref -> capturedReference = ref; null }
        }

        builder.build(lookup, referenceResolver)

        assertEquals(idRef, capturedReference)
    }

    // endregion
}