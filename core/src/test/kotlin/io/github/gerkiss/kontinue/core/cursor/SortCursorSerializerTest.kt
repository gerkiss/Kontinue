package io.github.gerkiss.kontinue.core.cursor

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorAnchor
import io.github.gerkiss.kontinue.core.SortDirection
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SortCursorSerializerTest {

    private val serializer = DefaultSortCursorSerializer

    private fun anchor(field: String, direction: SortDirection = SortDirection.ASC, value: String? = null) =
        SortCursorAnchor(field = field, direction = direction, value = value)

    private fun encodeBase64(json: String) = Base64.UrlSafe.encode(json.toByteArray(Charsets.UTF_8))
    private fun decodeBase64(token: String) = Base64.UrlSafe.decode(token).toString(Charsets.UTF_8)

    // region Serialize

    @Test
    fun `given a cursor, when serialized, then token is the expected base64 and decodes to expected json`() {
        val cursor = SortCursor(
            version = 1,
            anchors = listOf(anchor("id", SortDirection.ASC, value = "42"))
        )
        val expectedJson = """{"version":1,"anchors":[{"field":"id","direction":"asc","value":"42"}]}"""
        val expectedBase64 = encodeBase64(expectedJson)

        val result = serializer.serialize(cursor)

        assertEquals(expectedBase64, result)
        assertEquals(expectedJson, decodeBase64(result))
    }

    // endregion

    // region Deserialize

    @Test
    fun `given a valid token, when deserialized, then correct cursor is returned`() {
        val json = """{"version":1,"anchors":[{"field":"id","direction":"asc","value":"42"}]}"""

        val result = serializer.deserialize(encodeBase64(json))

        val expected = SortCursor(
            version = 1,
            anchors = listOf(anchor("id", SortDirection.ASC, value = "42"))
        )
        assertEquals(expected, result)
    }

    @Test
    fun `given a token with unknown json fields, when deserialized, then extra fields are ignored`() {
        val json =
            """{"version":2,"anchors":[{"field":"id","direction":"asc","value":"1","extra":"ignored"}],"unknownField":true}"""

        val result = serializer.deserialize(encodeBase64(json))

        val expected = SortCursor(
            version = 2,
            anchors = listOf(anchor("id", SortDirection.ASC, value = "1"))
        )
        assertEquals(expected, result)
    }

    // endregion

    // region Round-trip

    @Test
    fun `given a cursor with a single anchor, when serialized then deserialized, then original cursor is returned`() {
        val original = SortCursor(anchors = listOf(anchor("id", value = "42")))

        val result = serializer.deserialize(serializer.serialize(original))

        assertEquals(original, result)
    }

    @Test
    fun `given a cursor with multiple anchors, when serialized then deserialized, then original cursor is returned`() {
        val original = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = "Alice"),
                anchor("age", SortDirection.DESC, value = "30"),
                anchor("id", SortDirection.ASC, value = "99")
            )
        )

        val result = serializer.deserialize(serializer.serialize(original))

        assertEquals(original, result)
    }

    @Test
    fun `given a cursor with a null anchor value, when serialized then deserialized, then null value is preserved`() {
        val original = SortCursor(anchors = listOf(anchor("id", value = null)))

        val result = serializer.deserialize(serializer.serialize(original))

        assertEquals(original, result)
    }

    // endregion

    // region Error handling

    @Test
    fun `given an invalid base64 token, when deserialized, then null is returned`() {
        val result = serializer.deserialize("not valid base64")

        assertNull(result)
    }

    @Test
    fun `given a valid base64 but invalid json token, when deserialized, then null is returned`() {
        val result = serializer.deserialize(encodeBase64("not valid json"))

        assertNull(result)
    }

    @Test
    fun `given a token naming a direction that does not exist, when deserialized, then null is returned`() {
        val json = """{"version":1,"anchors":[{"field":"id","direction":"sideways","value":"42"}]}"""

        val result = serializer.deserialize(encodeBase64(json))

        assertNull(result)
    }

    @Test
    fun `given an empty string token, when deserialized, then null is returned`() {
        val result = serializer.deserialize("")

        assertNull(result)
    }

    // endregion
}