package io.github.gerkiss.kontinue.exposed.helpers

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * The in-memory H2 databases the tests run against, one of each per run.
 *
 * `DB_CLOSE_DELAY=-1` is what makes them outlive a transaction. Each [withDatabaseContext] opens
 * and closes a connection of its own, and without it H2 would drop the database along with the last
 * one, taking the schema a test created with it.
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
 * Runs [block] in a transaction against the shared database.
 *
 * More than running a query needs this. Exposed reads the dialect from the thread-local
 * transaction, so an expression built over a column cannot be rendered to SQL — nor compared to
 * another expression for equality, which goes through the same rendering — without one.
 */
fun <T> withDatabaseContext(block: () -> T): T = transaction(TestDatabase.db) { block() }

/** Same as [withDatabaseContext], but with a dialect that stores several types differently. */
fun <T> withMysqlModeDatabaseContext(block: () -> T): T = transaction(TestDatabase.mysqlModeDb) { block() }
