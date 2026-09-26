package io.github.gerkiss.kontinue.core

import io.github.gerkiss.kontinue.core.helpers.assertQualifiedName
import io.github.gerkiss.kontinue.core.helpers.sortField
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceResolverStub
import io.github.gerkiss.kontinue.core.stubs.sortFieldReferenceStub
import io.github.gerkiss.kontinue.core.stubs.toStringValueMapper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
    fun `given non-null value, when encodeValue is called, then string representation is returned`() {
        val field = sortField(valueMapper = toStringValueMapper { it.toInt() })

        assertEquals("42", field.encodeValue(42))
    }

    @Test
    fun `given null value, when encodeValue is called, then null is returned`() {
        val field = sortField(valueMapper = toStringValueMapper { it.toInt() })

        assertNull(field.encodeValue(null))
    }

    // endregion

    // region decodeValue

    @Test
    fun `given string value, when decodeValue is called, then parsed value is returned`() {
        val field = sortField(valueMapper = toStringValueMapper { it.toInt() })

        assertEquals(42, field.decodeValue("42"))
    }

    @Test
    fun `given null value, when decodeValue is called, then null is returned`() {
        val field = sortField(valueMapper = toStringValueMapper { it.toInt() })

        assertNull(field.decodeValue(null))
    }

    // endregion

    // region resolveReference

    @Test
    fun `given a resolver that returns a value, when resolveReference is called, then encoded value is returned`() {
        val field = sortField(valueMapper = toStringValueMapper { it.toInt() })
        val resolver = sortFieldReferenceResolverStub { onResolve = { 99 } }

        assertEquals("99", field.resolveReference(resolver))
    }

    @Test
    fun `given a resolver that returns null, when resolveReference is called, then null is returned`() {
        val field = sortField(valueMapper = toStringValueMapper { it.toInt() })
        val resolver = sortFieldReferenceResolverStub { onResolve = { null } }

        assertNull(field.resolveReference(resolver))
    }

    @Test
    fun `given a field with a reference, when resolveReference is called, then the resolver receives that reference`() {
        val reference = sortFieldReferenceStub<Int>()
        val field = sortField(
            reference = reference,
            valueMapper = toStringValueMapper { it.toInt() }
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
