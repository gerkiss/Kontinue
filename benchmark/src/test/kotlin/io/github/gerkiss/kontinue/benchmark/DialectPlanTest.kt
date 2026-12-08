package io.github.gerkiss.kontinue.benchmark

import org.jetbrains.exposed.v1.core.LongColumnType
import org.jetbrains.exposed.v1.core.VarCharColumnType
import kotlin.test.Test
import kotlin.test.assertEquals

class DialectPlanTest {

    // region H2

    @Test
    fun `given an H2 plan reading a sorted index from a condition on the last column, when read, then it seeks`() {
        val plan = """
            SELECT "PUBLIC"."T"."ID", "PUBLIC"."T"."TITLE" FROM "PUBLIC"."T"
             /* PUBLIC.I: TITLE IS NULL
                AND ID > ?1
             */
            WHERE ("TITLE" IS NULL) AND ("ID" > ?1)
            ORDER BY 2 NULLS LAST, 1
            FETCH FIRST 21 ROWS ONLY
            /* index sorted */
        """.trimIndent()

        val read = Engine.H2.dialect().readPlan(plan, "ID")

        assertEquals(Plan.SEEK, read)
    }

    @Test
    fun `given an H2 plan reading a sorted index from a condition on the first column only, when read, then it seeks partially`() {
        val plan = """
            SELECT "PUBLIC"."T"."ID", "PUBLIC"."T"."TITLE" FROM "PUBLIC"."T"
             /* PUBLIC.I: TITLE >= ?1 */
            WHERE ("TITLE" >= ?1) AND (("TITLE" > ?2) OR (("TITLE" = ?3) AND ("ID" > ?4)))
            ORDER BY 2, 1
            FETCH FIRST 21 ROWS ONLY
            /* index sorted */
        """.trimIndent()

        val read = Engine.H2.dialect().readPlan(plan, "ID")

        assertEquals(Plan.PARTIAL_SEEK, read)
    }

    @Test
    fun `given an H2 plan reading a sorted index without a condition, when read, then it scans`() {
        val plan = """
            SELECT "PUBLIC"."T"."ID", "PUBLIC"."T"."TITLE" FROM "PUBLIC"."T"
             /* PUBLIC.I */
            WHERE ("TITLE" > 'b') OR (("TITLE" = 'b') AND ("ID" > CAST(3 AS BIGINT)))
            ORDER BY 2, 1
            FETCH FIRST 21 ROWS ONLY
            /* index sorted */
        """.trimIndent()

        val read = Engine.H2.dialect().readPlan(plan, "ID")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given an H2 plan joining a table by its key to an index read without a condition, when read, then it scans`() {
        val plan = """
            SELECT
                "M"."ID",
                "E"."NOTE"
            FROM "PUBLIC"."M"
                /* PUBLIC.I */
            LEFT OUTER JOIN "PUBLIC"."E"
                /* PUBLIC.PRIMARY_KEY_45: ID = M.ID */
                ON "M"."ID" = "E"."ID"
            ORDER BY "M"."TITLE", 1
            FETCH FIRST 21 ROWS ONLY
            /* index sorted */
        """.trimIndent()

        val read = Engine.H2.dialect().readPlan(plan, "ID")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given an H2 plan without a sorted index, when read, then it sorts`() {
        val plan = """
            SELECT "PUBLIC"."T"."ID", "PUBLIC"."T"."TITLE", "PUBLIC"."T"."STATUS" FROM "PUBLIC"."T"
             /* PUBLIC.I */
            ORDER BY 2, 3
            FETCH FIRST 21 ROWS ONLY
        """.trimIndent()

        val read = Engine.H2.dialect().readPlan(plan, "ID")

        assertEquals(Plan.SORT, read)
    }

    // endregion

    // region PostgreSQL

    @Test
    fun `given a PostgreSQL plan whose first scan has an index condition, when read, then it seeks`() {
        val plan = """
            Limit  (cost=0.71..8.82 rows=21 width=44)
              ->  Nested Loop Left Join  (cost=0.71..37103.44 rows=96042 width=44)
                    ->  Index Only Scan using idx_kontinue_bench_title on kontinue_bench_title  (cost=0.42..4406.47 rows=96042 width=22)
                          Index Cond: (ROW(title, id) >= ROW('title_0001000'::text, '2000'::bigint))
                          Filter: (((title)::text > 'title_0001000'::text) OR (((title)::text = 'title_0001000'::text) AND (id > '2000'::bigint)))
                    ->  Index Scan using kontinue_bench_title_note_pkey on kontinue_bench_title_note  (cost=0.29..0.34 rows=1 width=22)
                          Index Cond: (id = kontinue_bench_title.id)
        """.trimIndent()

        val read = Engine.POSTGRESQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SEEK, read)
    }

    @Test
    fun `given a PostgreSQL plan whose first scan has an index condition on the first column only, when read, then it seeks partially`() {
        val plan = """
            Limit  (cost=0.42..1.37 rows=21 width=22)
              ->  Index Only Scan using idx_kontinue_bench_title on kontinue_bench_title  (cost=0.42..4448.68 rows=98001 width=22)
                    Index Cond: (title >= ${'$'}1)
                    Filter: (((title)::text > ${'$'}2) OR (((title)::text = ${'$'}3) AND (id > ${'$'}4)))
        """.trimIndent()

        val read = Engine.POSTGRESQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.PARTIAL_SEEK, read)
    }

    @Test
    fun `given a PostgreSQL plan whose index scan only filters, when read, then it scans`() {
        val plan = """
            Limit  (cost=0.42..1.33 rows=21 width=22)
              ->  Index Only Scan using idx_kontinue_bench_title on kontinue_bench_title  (cost=0.42..4242.42 rows=98001 width=22)
                    Filter: (((title)::text > 'title_0001000'::text) OR (((title)::text = 'title_0001000'::text) AND (id > '2000'::bigint)))
        """.trimIndent()

        val read = Engine.POSTGRESQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given a PostgreSQL plan whose first scan only filters and whose joined table has an index condition, when read, then it scans`() {
        val plan = """
            Limit  (cost=0.71..8.76 rows=21 width=44)
              ->  Nested Loop Left Join  (cost=0.71..37546.37 rows=98000 width=44)
                    ->  Index Only Scan using idx_kontinue_bench_title on kontinue_bench_title  (cost=0.42..4242.42 rows=98000 width=22)
                          Filter: (((title)::text > 'title_0001000'::text) OR (((title)::text = 'title_0001000'::text) AND (id > '2000'::bigint)))
                    ->  Index Scan using kontinue_bench_title_note_pkey on kontinue_bench_title_note  (cost=0.29..0.34 rows=1 width=22)
                          Index Cond: (id = kontinue_bench_title.id)
        """.trimIndent()

        val read = Engine.POSTGRESQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given a PostgreSQL plan with a sort node, when read, then it sorts`() {
        val plan = """
            Limit  (cost=15840.78..15840.83 rows=20 width=44)
              ->  Sort  (cost=15590.83..15840.83 rows=100000 width=44)
                    Sort Key: kontinue_bench_title.title, kontinue_bench_title.id
                    ->  Hash Left Join  (cost=2310.00..4209.51 rows=100000 width=44)
                          Hash Cond: (kontinue_bench_title.id = kontinue_bench_title_note.id)
                          ->  Seq Scan on kontinue_bench_title  (cost=0.00..1637.00 rows=100000 width=22)
                          ->  Hash  (cost=1310.00..1310.00 rows=80000 width=22)
                                ->  Seq Scan on kontinue_bench_title_note  (cost=0.00..1310.00 rows=80000 width=22)
        """.trimIndent()

        val read = Engine.POSTGRESQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SORT, read)
    }

    @Test
    fun `given a query with arguments, when PostgreSQL is asked for its plan, then it prepares the query and explains the run after five runs`() {
        val arguments = listOf(VarCharColumnType(20) to "b", LongColumnType() to 3L)
        val query = RanQuery("SELECT id FROM t WHERE title > ? AND id > ?", arguments)
        val statements = mutableListOf<String>()

        val plan = Engine.POSTGRESQL.dialect().explain(query) { sql, _ ->
            statements += sql
            if (sql.startsWith("EXPLAIN")) listOf("Limit", "  ->  Seq Scan on t") else emptyList()
        }

        val expected = listOf(
            "PREPARE kontinue_plan AS SELECT id FROM t WHERE title > \$1 AND id > \$2",
            "EXECUTE kontinue_plan('b', 3)",
            "EXECUTE kontinue_plan('b', 3)",
            "EXECUTE kontinue_plan('b', 3)",
            "EXECUTE kontinue_plan('b', 3)",
            "EXECUTE kontinue_plan('b', 3)",
            "EXPLAIN EXECUTE kontinue_plan('b', 3)",
            "DEALLOCATE kontinue_plan"
        )
        assertEquals(expected, statements)
        assertEquals("Limit\n  ->  Seq Scan on t", plan)
    }

    @Test
    fun `given a query without arguments, when PostgreSQL is asked for its plan, then it runs the prepared query without a value list`() {
        val query = RanQuery("SELECT id FROM t ORDER BY id LIMIT 20 OFFSET 2000", emptyList())
        val statements = mutableListOf<String>()

        Engine.POSTGRESQL.dialect().explain(query) { sql, _ ->
            statements += sql
            emptyList()
        }

        val explained = statements.last { it.startsWith("EXPLAIN") }
        assertEquals("EXPLAIN EXECUTE kontinue_plan", explained)
    }

    // endregion

    // region MySQL

    @Test
    fun `given a MySQL plan reading the first table by an index range, when read, then it seeks`() {
        val plan = """
            -> Limit: 21 row(s)  (cost=28601 rows=21)
                -> Nested loop left join  (cost=28601 rows=50063)
                    -> Filter: ((kontinue_bench_title.title > 'title_0001000') or ((kontinue_bench_title.title = 'title_0001000') and (kontinue_bench_title.id > 2000)))  (cost=11079 rows=50063)
                        -> Covering index range scan on kontinue_bench_title using idx_kontinue_bench_title over (title = 'title_0001000' AND 2000 < id) OR ('title_0001000' < title)  (cost=11079 rows=50063)
                    -> Single-row index lookup on kontinue_bench_title_note using PRIMARY (id=kontinue_bench_title.id)  (cost=0.25 rows=1)
        """.trimIndent()

        val read = Engine.MYSQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SEEK, read)
    }

    @Test
    fun `given a MySQL plan reading the first table by a range on the first column only, when read, then it seeks partially`() {
        val plan = """
            -> Limit: 21 row(s)  (cost=11079 rows=21)
                -> Filter: ((kontinue_bench_title.title > 'title_0001000') or ((kontinue_bench_title.title = 'title_0001000') and (kontinue_bench_title.id > 2000)))  (cost=11079 rows=50063)
                    -> Covering index range scan on kontinue_bench_title using idx_kontinue_bench_title over ('title_0001000' <= title)  (cost=11079 rows=50063)
        """.trimIndent()

        val read = Engine.MYSQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.PARTIAL_SEEK, read)
    }

    @Test
    fun `given a MySQL plan reading the whole index, when read, then it scans`() {
        val plan = """
            -> Limit: 21 row(s)  (cost=0.0122 rows=21)
                -> Filter: ((kontinue_bench_status.`status` > 'A') or ((kontinue_bench_status.`status` = 'A') and (kontinue_bench_status.id > 2000)))  (cost=0.0122 rows=21)
                    -> Covering index scan on kontinue_bench_status using idx_kontinue_bench_status  (cost=0.0122 rows=21)
        """.trimIndent()

        val read = Engine.MYSQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given a MySQL plan reading the whole index of the first table and looking up a joined row, when read, then it scans`() {
        val plan = """
            -> Limit/Offset: 20/2000 row(s)  (cost=25239 rows=20)
                -> Nested loop left join  (cost=25239 rows=2020)
                    -> Covering index scan on kontinue_bench_title using idx_kontinue_bench_title  (cost=5.53 rows=2020)
                    -> Single-row index lookup on kontinue_bench_title_note using PRIMARY (id=kontinue_bench_title.id)  (cost=0.25 rows=1)
        """.trimIndent()

        val read = Engine.MYSQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given a MySQL plan with a sort, when read, then it sorts`() {
        val plan = """
            -> Limit/Offset: 20/2000 row(s)  (cost=10068 rows=20)
                -> Sort: (kontinue_bench_nullable_title.title is null), kontinue_bench_nullable_title.title, kontinue_bench_nullable_title.id, limit input to 2020 row(s) per chunk  (cost=10068 rows=99960)
                    -> Covering index scan on kontinue_bench_nullable_title using idx_kontinue_bench_nullable_title  (cost=10068 rows=99960)
        """.trimIndent()

        val read = Engine.MYSQL.dialect().readPlan(plan, "id")

        assertEquals(Plan.SORT, read)
    }

    // endregion

    // region SQLite

    @Test
    fun `given an SQLite plan searching an index from the last column, when read, then it seeks`() {
        val plan = "4 0 216 SEARCH t USING COVERING INDEX i ((title,id)>(?,?))"

        val read = Engine.SQLITE.dialect().readPlan(plan, "id")

        assertEquals(Plan.SEEK, read)
    }

    @Test
    fun `given an SQLite plan searching an index from the first column only, when read, then it seeks partially`() {
        val plan = "5 0 196 SEARCH m USING COVERING INDEX i (title>?)"

        val read = Engine.SQLITE.dialect().readPlan(plan, "id")

        assertEquals(Plan.PARTIAL_SEEK, read)
    }

    @Test
    fun `given an SQLite plan scanning an index, when read, then it scans`() {
        val plan = "5 0 225 SCAN t USING INDEX i"

        val read = Engine.SQLITE.dialect().readPlan(plan, "id")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given an SQLite plan scanning an index and searching a joined table by its key, when read, then it scans`() {
        val plan = """
            5 0 216 SCAN m USING COVERING INDEX i
            7 0 45 SEARCH e USING INTEGER PRIMARY KEY (rowid=?) LEFT-JOIN
        """.trimIndent()

        val read = Engine.SQLITE.dialect().readPlan(plan, "id")

        assertEquals(Plan.SCAN, read)
    }

    @Test
    fun `given an SQLite plan with a temporary b-tree for the order, when read, then it sorts`() {
        val plan = """
            5 0 225 SCAN t USING INDEX i
            27 0 0 USE TEMP B-TREE FOR LAST TERM OF ORDER BY
        """.trimIndent()

        val read = Engine.SQLITE.dialect().readPlan(plan, "id")

        assertEquals(Plan.SORT, read)
    }

    // endregion
}
