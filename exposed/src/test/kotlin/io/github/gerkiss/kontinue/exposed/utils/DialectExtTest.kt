package io.github.gerkiss.kontinue.exposed.utils

import org.jetbrains.exposed.v1.core.vendors.H2Dialect
import org.jetbrains.exposed.v1.core.vendors.MariaDBDialect
import org.jetbrains.exposed.v1.core.vendors.MysqlDialect
import org.jetbrains.exposed.v1.core.vendors.OracleDialect
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLDialect
import org.jetbrains.exposed.v1.core.vendors.PostgreSQLNGDialect
import org.jetbrains.exposed.v1.core.vendors.SQLServerDialect
import org.jetbrains.exposed.v1.core.vendors.SQLiteDialect
import kotlin.test.Test
import kotlin.test.assertEquals

class DialectExtTest {

    // region row value support

    @Test
    fun `given PostgreSQL and SQLite, when checked for row value support, then every one of them seeks on row values`() {
        val dialects = listOf(PostgreSQLDialect(), PostgreSQLNGDialect(), SQLiteDialect())

        val seeking = dialects.filter { it.seeksOnRowValues() }

        assertEquals(dialects, seeking)
    }

    @Test
    fun `given H2, MySQL, MariaDB, Oracle and SQL Server, when checked for row value support, then none of them seeks on row values`() {
        val dialects = listOf(H2Dialect(), MysqlDialect(), MariaDBDialect(), OracleDialect(), SQLServerDialect())

        val seeking = dialects.filter { it.seeksOnRowValues() }

        assertEquals(emptyList(), seeking)
    }

    // endregion
}
