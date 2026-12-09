package io.github.gerkiss.kontinue.exposed.helpers

import org.jetbrains.exposed.v1.core.SqlLogger
import org.jetbrains.exposed.v1.core.Transaction
import org.jetbrains.exposed.v1.core.statements.StatementContext
import org.jetbrains.exposed.v1.core.statements.expandArgs
import org.jetbrains.exposed.v1.core.vendors.H2Dialect
import org.jetbrains.exposed.v1.core.vendors.MysqlDialect
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.io.path.createTempFile

/**
 * The databases the tests run against, one of each per run, each named after its engine, and the
 * [default] one a test uses when it needs no particular engine.
 *
 * `DB_CLOSE_DELAY=-1` is what makes the H2 ones outlive a transaction. Each transaction opens and
 * closes a connection of its own, and without it H2 would drop the database along with the last
 * one, taking the schema a test created with it.
 */
object TestDatabase {

    /** The database a test runs against when it needs no particular engine. It is [h2]. */
    val default: Database get() = h2

    /** In-memory H2. */
    val h2: Database by lazy {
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
    val h2MysqlMode: Database by lazy {
        Database.connect(
            url = "jdbc:h2:mem:pagination_test_mysql_${System.nanoTime()};MODE=MySQL;DB_CLOSE_DELAY=-1",
            driver = "org.h2.Driver"
        )
    }

    /**
     * SQLite, a database that seeks on row values, so the row value bound of Fast mode runs as SQL
     * here and nowhere on H2. A file rather than memory, so the schema outlives each connection.
     */
    val sqlite: Database by lazy {
        val file = createTempFile("pagination_test_", ".sqlite").toFile().apply { deleteOnExit() }

        Database.connect(url = "jdbc:sqlite:${file.absolutePath}", driver = "org.sqlite.JDBC")
    }
}

/** Whether this database runs a FULL join, which H2 and MySQL do not. */
val Database.supportsFullJoin: Boolean get() = dialect !is H2Dialect && dialect !is MysqlDialect

/**
 * Runs [block] in a transaction against [TestDatabase.default].
 *
 * More than running a query needs this. Exposed reads the dialect from the thread-local
 * transaction, so an expression built over a column cannot be rendered to SQL — nor compared to
 * another expression for equality, which goes through the same rendering — without one.
 */
fun <T> withDatabaseContext(block: () -> T): T = transaction(TestDatabase.default) { block() }

/** Same as [withDatabaseContext], but against [TestDatabase.h2], for a test about H2 itself. */
fun <T> withH2Context(block: () -> T): T = transaction(TestDatabase.h2) { block() }

/**
 * Same as [withDatabaseContext], but against [TestDatabase.h2MysqlMode], a dialect that stores
 * several types differently.
 */
fun <T> withH2MysqlModeContext(block: () -> T): T = transaction(TestDatabase.h2MysqlMode) { block() }

/** Same as [withDatabaseContext], but against [TestDatabase.sqlite]. */
fun <T> withSqliteContext(block: () -> T): T = transaction(TestDatabase.sqlite) { block() }

/**
 * Runs [block] in a transaction against [TestDatabase.default] and returns the one statement it sent,
 * with its arguments written in.
 */
fun sqlSentBy(block: () -> Unit): String {
    val statements = mutableListOf<String>()

    transaction(TestDatabase.default) {
        addLogger(object : SqlLogger {
            override fun log(context: StatementContext, transaction: Transaction) {
                statements += context.expandArgs(transaction)
            }
        })
        block()
    }

    return statements.single()
}
