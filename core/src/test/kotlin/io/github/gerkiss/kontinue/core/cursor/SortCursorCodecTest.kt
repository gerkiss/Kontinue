package io.github.gerkiss.kontinue.core.cursor

import io.github.gerkiss.kontinue.core.SortCursor
import io.github.gerkiss.kontinue.core.SortCursorAnchor
import io.github.gerkiss.kontinue.core.SortDirection
import kotlin.io.encoding.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SortCursorCodecTest {

    private val codec = DefaultSortCursorCodec

    private fun anchor(field: String, direction: SortDirection = SortDirection.ASC, value: String? = null) =
        SortCursorAnchor(field = field, direction = direction, value = value)

    private fun encodeBase64(json: String) = Base64.UrlSafe.encode(json.toByteArray(Charsets.UTF_8))
    private fun decodeBase64(token: String) = Base64.UrlSafe.decode(token).toString(Charsets.UTF_8)

    // region Encode

    @Test
    fun `given a cursor, when encoded, then token is the expected base64 and decodes to expected json`() {
        val cursor = SortCursor(
            version = 1,
            anchors = listOf(anchor("id", SortDirection.ASC, value = "42"))
        )
        val expectedJson = """{"version":1,"anchors":[{"field":"id","direction":"ASC","value":"42"}]}"""
        val expectedBase64 = encodeBase64(expectedJson)

        val result = codec.encode(cursor)

        assertEquals(expectedBase64, result)
        assertEquals(expectedJson, decodeBase64(result))
    }

    // endregion

    // region Decode

    @Test
    fun `given a valid token, when decoded, then correct cursor is returned`() {
        val json = """{"version":1,"anchors":[{"field":"id","direction":"ASC","value":"42"}]}"""

        val result = codec.decode(encodeBase64(json))

        val expected = SortCursor(
            version = 1,
            anchors = listOf(anchor("id", SortDirection.ASC, value = "42"))
        )
        assertEquals(expected, result)
    }

    @Test
    fun `given a token with unknown json fields, when decoded, then extra fields are ignored`() {
        val json =
            """{"version":2,"anchors":[{"field":"id","direction":"ASC","value":"1","extra":"ignored"}],"unknownField":true}"""

        val result = codec.decode(encodeBase64(json))

        val expected = SortCursor(
            version = 2,
            anchors = listOf(anchor("id", SortDirection.ASC, value = "1"))
        )
        assertEquals(expected, result)
    }

    // endregion

    // region Round-trip

    @Test
    fun `given a cursor with a single anchor, when encoded then decoded, then original cursor is returned`() {
        val original = SortCursor(anchors = listOf(anchor("id", value = "42")))

        val result = codec.decode(codec.encode(original))

        assertEquals(original, result)
    }

    @Test
    fun `given a cursor with multiple anchors, when encoded then decoded, then original cursor is returned`() {
        val original = SortCursor(
            anchors = listOf(
                anchor("name", SortDirection.ASC, value = "Alice"),
                anchor("age", SortDirection.DESC, value = "30"),
                anchor("id", SortDirection.ASC, value = "99")
            )
        )

        val result = codec.decode(codec.encode(original))

        assertEquals(original, result)
    }

    @Test
    fun `given a cursor with a null anchor value, when encoded then decoded, then null value is preserved`() {
        val original = SortCursor(anchors = listOf(anchor("id", value = null)))

        val result = codec.decode(codec.encode(original))

        assertEquals(original, result)
    }

    // endregion

    // region Error handling

    @Test
    fun `given an invalid base64 token, when decoded, then null is returned`() {
        val result = codec.decode("not valid base64")

        assertNull(result)
    }

    @Test
    fun `given a valid base64 but invalid json token, when decoded, then null is returned`() {
        val result = codec.decode(encodeBase64("not valid json"))

        assertNull(result)
    }

    @Test
    fun `given an empty string token, when decoded, then null is returned`() {
        val result = codec.decode("")

        assertNull(result)
    }

    // endregion
}