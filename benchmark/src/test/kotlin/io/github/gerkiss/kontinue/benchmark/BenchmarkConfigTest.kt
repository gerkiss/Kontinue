package io.github.gerkiss.kontinue.benchmark

import java.util.Properties
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BenchmarkConfigTest {

    private fun properties(vararg entries: Pair<String, String>): Properties =
        Properties().apply { entries.forEach { (key, value) -> setProperty(key, value) } }

    // region defaults

    @Test
    fun `given no settings, when config read, then every shared setting has its default value`() {
        val config = BenchmarkConfig.from(properties())

        assertEquals(1_000_000, config.rows)
        assertEquals(20, config.pageSize)
        assertEquals(5, config.warmup)
        assertEquals(15, config.iterations)
        assertTrue(config.cleanup)
    }

    @Test
    fun `given no settings, when config read, then no database is enabled`() {
        val config = BenchmarkConfig.from(properties())

        assertEquals(emptyList(), config.databases)
    }

    // endregion

    // region databases

    @Test
    fun `given a database that is enabled, when config read, then its connection settings are carried`() {
        val settings = properties(
            "postgresql.enabled" to "true",
            "postgresql.url" to "jdbc:postgresql://localhost/bench",
            "postgresql.user" to "bench",
            "postgresql.password" to "secret"
        )

        val config = BenchmarkConfig.from(settings)

        val expected = DatabaseSettings(Engine.POSTGRESQL, "jdbc:postgresql://localhost/bench", "bench", "secret")
        assertEquals(listOf(expected), config.databases)
    }

    @Test
    fun `given a database with a blank user and password, when config read, then both are absent`() {
        val settings = properties(
            "h2.enabled" to "true",
            "h2.url" to "jdbc:h2:mem:bench",
            "h2.user" to "",
            "h2.password" to ""
        )

        val database = BenchmarkConfig.from(settings).databases.single()

        assertNull(database.user)
        assertNull(database.password)
    }

    @Test
    fun `given a database that is not enabled, when config read, then it is left out even with a url`() {
        val settings = properties(
            "mysql.enabled" to "false",
            "mysql.url" to "jdbc:mysql://localhost/bench"
        )

        val config = BenchmarkConfig.from(settings)

        assertEquals(emptyList(), config.databases)
    }

    @Test
    fun `given a database that is enabled without a url, when config read, then IllegalArgumentException is thrown`() {
        val settings = properties("mysql.enabled" to "true")

        val exception = assertFailsWith<IllegalArgumentException> { BenchmarkConfig.from(settings) }

        assertContains(exception.message.orEmpty(), "mysql.url")
    }

    // endregion

    // region overriding

    @Test
    fun `given two sources that set the same key, when config read, then the later one wins`() {
        val shared = properties("rows" to "5000", "pageSize" to "10")
        val local = properties("rows" to "9000")

        val config = BenchmarkConfig.from(shared, local)

        assertEquals(9000, config.rows)
        assertEquals(10, config.pageSize)
    }

    // endregion

    // region cases

    @Test
    fun `given no cases setting, when config read, then every case runs`() {
        val config = BenchmarkConfig.from(properties())

        assertNull(config.cases)
    }

    @Test
    fun `given a cases setting, when config read, then its text is carried without surrounding spaces`() {
        val settings = properties("cases" to " nullable ")

        val config = BenchmarkConfig.from(settings)

        assertEquals("nullable", config.cases)
    }

    @Test
    fun `given a blank cases setting, when config read, then every case runs`() {
        val settings = properties("cases" to "  ")

        val config = BenchmarkConfig.from(settings)

        assertNull(config.cases)
    }

    // endregion

    // region invalid settings

    @Test
    fun `given a rows setting that is not a number, when config read, then IllegalArgumentException is thrown`() {
        val settings = properties("rows" to "many")

        val exception = assertFailsWith<IllegalArgumentException> { BenchmarkConfig.from(settings) }

        assertContains(exception.message.orEmpty(), "rows")
        assertContains(exception.message.orEmpty(), "many")
    }

    @Test
    fun `given a cleanup setting that is not a boolean, when config read, then IllegalArgumentException is thrown`() {
        val settings = properties("cleanup" to "maybe")

        val exception = assertFailsWith<IllegalArgumentException> { BenchmarkConfig.from(settings) }

        assertContains(exception.message.orEmpty(), "cleanup")
        assertContains(exception.message.orEmpty(), "maybe")
    }

    @Test
    fun `given too few rows for the page size, when config read, then IllegalArgumentException is thrown`() {
        val settings = properties("rows" to "100", "pageSize" to "20")

        val exception = assertFailsWith<IllegalArgumentException> { BenchmarkConfig.from(settings) }

        assertContains(exception.message.orEmpty(), "100")
        assertContains(exception.message.orEmpty(), "20")
    }

    // endregion
}
