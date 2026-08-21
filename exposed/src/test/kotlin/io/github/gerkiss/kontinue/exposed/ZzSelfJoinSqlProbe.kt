package io.github.gerkiss.kontinue.exposed

import io.github.gerkiss.kontinue.core.Pagination
import io.github.gerkiss.kontinue.core.RawPageRequest
import io.github.gerkiss.kontinue.core.SortDirection
import io.github.gerkiss.kontinue.core.helpers.paginationConfig
import io.github.gerkiss.kontinue.exposed.helpers.withDatabaseContext
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.StdOutSqlLogger
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.alias
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.TransactionManager
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.select
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

private object ProbeReviews : Table("probe_reviews"), SortableTable {
    val id = integer("id")
    val bookId = integer("book_id")
    val rating = integer("rating")

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(rating)
    }
}

class ZzSelfJoinSqlProbe {

    private val pagination = Pagination(paginationConfig { defaultSortDirection = SortDirection.ASC })
    private val other = ProbeReviews.alias("other_reviews")

    @BeforeTest
    fun setup() = withDatabaseContext {
        SchemaUtils.create(ProbeReviews)
        (1..3).forEach { n -> ProbeReviews.insert { it[id] = n; it[bookId] = 1; it[rating] = n } }
    }

    @AfterTest
    fun teardown() = withDatabaseContext { SchemaUtils.drop(ProbeReviews) }

    private fun selfJoin() =
        ProbeReviews.join(other, JoinType.INNER, ProbeReviews.bookId, other[ProbeReviews.bookId])
            .select(ProbeReviews.id, ProbeReviews.rating, other[ProbeReviews.id], other[ProbeReviews.rating])

    private fun request(pageSize: String, cursor: String? = null) =
        pagination.normalizeRequest(RawPageRequest(pageSize = pageSize, cursor = cursor, sorts = emptyList()))

    @Test
    fun `probe derived`() = withDatabaseContext {
        TransactionManager.current().addLogger(StdOutSqlLogger)
        println("### GROUND TRUTH ###")
        val all = selfJoin().map { it[ProbeReviews.id] to it[other[ProbeReviews.id]] }
        println("rows = $all")

        println("### DERIVED TIE-BREAKER, page 1 ###")
        val page1 = selfJoin().paginated(pagination, request("2"))
        println("applied = ${page1.metadata.appliedSorts.map { it.field }}")
        println("items = ${page1.items.map { it[ProbeReviews.id] to it[other[ProbeReviews.id]] }}")

        println("### DERIVED TIE-BREAKER, page 2 ###")
        val page2 = selfJoin().paginated(pagination, request("2", page1.nextCursor))
        println("items = ${page2.items.map { it[ProbeReviews.id] to it[other[ProbeReviews.id]] }}")
    }

    @Test
    fun `probe explicit alias`() = withDatabaseContext {
        TransactionManager.current().addLogger(StdOutSqlLogger)
        println("### EXPLICIT ALIAS TIE-BREAKER, page 1 ###")
        val page1 = selfJoin().paginated(
            pagination,
            request("2"),
            tieBreaker = listOf(ProbeReviews.id, other[ProbeReviews.id])
        )
        println("applied = ${page1.metadata.appliedSorts.map { it.field }}")
        println("items = ${page1.items.map { it[ProbeReviews.id] to it[other[ProbeReviews.id]] }}")

        println("### EXPLICIT ALIAS TIE-BREAKER, page 2 ###")
        val page2 = selfJoin().paginated(
            pagination,
            request("2", page1.nextCursor),
            tieBreaker = listOf(ProbeReviews.id, other[ProbeReviews.id])
        )
        println("items = ${page2.items.map { it[ProbeReviews.id] to it[other[ProbeReviews.id]] }}")
    }
}
