package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertQualifiedName
import io.github.gerkiss.kontinue.core.helpers.sortField
import io.github.gerkiss.kontinue.core.stubs.sortCursorValueCodecStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceResolverStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueCodec
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertSame

class SortFieldTest {

    // region qualifiedName

    @Test
    fun `given name and table, when qualifiedName is accessed, then it is tableName dot fieldName`() {
        val field = sortField<Int>(name = "title", table = "books")

        field.assertQualifiedName("books.title")
    }

    // endregion

    // region encodeValue

    @Test
    fun `given non-null value, when encodeValue is called, then the value codec encodes it`() {
        var captured: Int? = null
        val field = sortField(
            valueCodec = sortCursorValueCodecStub<Int> {
                onEncode = {
                    captured = it
                    "encoded"
                }
            }
        )

        val encoded = field.encodeValue(42)

        assertEquals(42, captured)
        assertEquals("encoded", encoded)
    }

    @Test
    fun `given null value, when encodeValue is called, then null is returned without calling the value codec`() {
        val field = sortField(valueCodec = sortCursorValueCodecStub<Int>())

        assertNull(field.encodeValue(null))
    }

    // endregion

    // region decodeValue

    @Test
    fun `given non-null value, when decodeValue is called, then the value codec decodes it`() {
        var captured: String? = null
        val field = sortField(
            valueCodec = sortCursorValueCodecStub<Int> {
                onDecode = {
                    captured = it
                    42
                }
            }
        )

        val decoded = field.decodeValue("anything")

        assertEquals("anything", captured)
        assertEquals(42, decoded)
    }

    @Test
    fun `given null value, when decodeValue is called, then null is returned without calling the value codec`() {
        val field = sortField(valueCodec = sortCursorValueCodecStub<Int>())

        assertNull(field.decodeValue(null))
    }

    @Test
    fun `given text the value codec rejects, when decodeValue is called, then InvalidCursorException is thrown`() {
        val failure = IllegalStateException("parse error")
        val field = sortField(
            valueCodec = sortCursorValueCodecStub<Int> { onDecode = { throw failure } },
            name = "title",
            table = "books"
        )

        val exception = assertFailsWith<InvalidCursorException> {
            field.decodeValue("bad")
        }

        val message = exception.message.orEmpty()
        assertContains(message, "bad")
        assertContains(message, "books.title")
        assertContains(message, "parse error")
        assertSame(failure, exception.cause)
    }

    // endregion

    // region resolveReference

    @Test
    fun `given a resolver that returns a value, when resolveReference is called, then encoded value is returned`() {
        val field = sortField(valueCodec = toStringValueCodec { it.toInt() })
        val resolver = sortFieldReferenceResolverStub { onResolve = { 99 } }

        assertEquals("99", field.resolveReference(resolver))
    }

    @Test
    fun `given a resolver that returns null, when resolveReference is called, then null is returned`() {
        val field = sortField(valueCodec = toStringValueCodec { it.toInt() })
        val resolver = sortFieldReferenceResolverStub { onResolve = { null } }

        assertNull(field.resolveReference(resolver))
    }

    @Test
    fun `given a field with a reference, when resolveReference is called, then the resolver receives that reference`() {
        val reference = sortFieldReferenceStub<Int>()
        val field = sortField(
            reference = reference,
            valueCodec = toStringValueCodec { it.toInt() }
        )
        var capturedReference: SortFieldReference<*>? = null
        val resolver = sortFieldReferenceResolverStub {
            onResolve = { ref ->
                capturedReference = ref
                null
            }
        }

        field.resolveReference(resolver)

        assertEquals(reference, capturedReference)
    }

    // endregion
}
