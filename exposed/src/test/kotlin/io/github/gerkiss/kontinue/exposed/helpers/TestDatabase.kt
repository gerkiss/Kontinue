package io.github.gerkiss.kontinue.exposed.helpers

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Provides a shared in-memory H2 database connection for tests that require an active
 * Exposed transaction context, such as executing queries or rendering SQL expressions.
 */
object TestDatabase {
    val db: Database by lazy {
        Database.connect(
            url = "jdbc:h2:mem:pagination_test_${System.nanoTime()};DB_CLOSE_DELAY=-1",
            driver = "org.h2.Driver"
        )
    }

    /**
     * H2 pretending to be MySQL, which is enough to change what Exposed hands the JDBC driver.
     * A UUID becomes a 16-byte array here and a `java.util.UUID` on the default H2, and a boolean
     * and a date change shape on other dialects in the same way. Cursor text must not.
     */
    val mysqlModeDb: Database by lazy {
        Database.connect(
            url = "jdbc:h2:mem:pagination_test_mysql_${System.nanoTime()};MODE=MySQL;DB_CLOSE_DELAY=-1",
            driver = "org.h2.Driver"
        )
    }
}

/**
 * Runs [block] inside a transaction context backed by the shared in-memory H2 database.
 * Use this for any test logic that requires an active Exposed transaction, such as executing
 * queries, rendering SQL expressions, or asserting against database results.
 */
fun <T> withDatabaseContext(block: () -> T): T = transaction(TestDatabase.db) { block() }

/** Same as [withDatabaseContext], but with a dialect that stores several types differently. */
fun <T> withMysqlModeDatabaseContext(block: () -> T): T = transaction(TestDatabase.mysqlModeDb) { block() }
