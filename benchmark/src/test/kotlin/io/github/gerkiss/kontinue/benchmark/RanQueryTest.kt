package io.github.gerkiss.kontinue.benchmark

import org.jetbrains.exposed.v1.core.LongColumnType
import org.jetbrains.exposed.v1.core.VarCharColumnType
import kotlin.test.Test
import kotlin.test.assertEquals

class RanQueryTest {

    @Test
    fun `given a query with a question mark inside a string literal, when its placeholders are numbered, then only the placeholders are`() {
        val sql = "SELECT id FROM t WHERE note <> 'why?' AND title > ? OR (title = ? AND id > ?)"
        val query = RanQuery(sql, emptyList())

        val numbered = query.numberedSql

        assertEquals("SELECT id FROM t WHERE note <> 'why?' AND title > \$1 OR (title = \$2 AND id > \$3)", numbered)
    }

    @Test
    fun `given a text and a number argument, when written as literals, then the text is quoted and escaped and the number is not`() {
        val arguments = listOf(VarCharColumnType(20) to "it's", LongColumnType() to 2000L)
        val query = RanQuery("SELECT id FROM t WHERE title > ? AND id > ?", arguments)

        val literals = query.literals

        assertEquals(listOf("'it''s'", "2000"), literals)
    }
}
