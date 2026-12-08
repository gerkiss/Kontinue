# Cursor pagination is easy — introducing Kontinue

![Kontinue: cursor (keyset) pagination for Kotlin & Exposed](images/cover.png)

## Why not OFFSET

`LIMIT 20 OFFSET 40` skips 40 rows and returns the next 20. When a row is inserted at the top between two requests, every row moves down by one, and the next page repeats a row the user has already seen.

A **cursor** is a pointer to the end of the items already returned. The next page asks for the rows after it, so an inserted row doesn't shift the next page. Markus Winand's [Use The Index, Luke](https://use-the-index-luke.com/no-offset) is the reference on the topic.

## The query behind the next page

Sorted by one column, `?sort=title,desc&limit=2`, the cursor holds the title and the id of the last row returned. The next page runs:

```sql
SELECT books.title, books.id FROM books
WHERE (books.title < 'Delta')
   OR ((books.title = 'Delta') AND (books.id < 4))
ORDER BY books.title DESC, books.id DESC
LIMIT 3
```

`books.id` is the **tie-breaker**: a unique column appended to the sort, so that no two rows compare equal. The `LIMIT` is one more than the page size, which tells whether a next page exists.

Sorted by two columns, `?sort=price,desc&sort=title&limit=2`, the condition gains a branch:

```sql
SELECT books.price, books.title, books.id FROM books
WHERE (books.price < 30)
   OR ((books.price = 30) AND (books.title > 'Delta'))
   OR ((books.price = 30) AND (books.title = 'Delta') AND (books.id > 4))
ORDER BY books.price DESC, books.title ASC, books.id ASC
LIMIT 3
```

Every further column adds another branch.

## Where hand-written cursors break

### Problem #1 — Ties

Two books with the same title: a page that ends between them skips or repeats one. The order needs a tie-breaker, and the right one depends on the query: the primary key, the keys of every joined table, or the `GROUP BY` columns.

### Problem #2 — Mixed directions

`price DESC, title ASC` can't be written as a row comparison like `(price, title) < (?, ?)`. It needs one `OR` branch per sort column, as in the queries above.

### Problem #3 — Nullable columns

`NULL < 'Delta'` is neither true nor false. Spring Data's documentation warns that nullable keyset properties lead to unexpected results.

### Problem #4 — Every sort is a different query

A new sort field, a different field order or a flipped direction changes every branch of the condition and the `ORDER BY` with it. Each sort a client can request means rewriting the whole SQL.

### Problem #5 — Foreign cursors

A cursor belongs to the sort order it was issued for. Sent with a different `sort`, it points at a boundary of another order.

## A paged endpoint in three steps

Kontinue handles it all for you. It writes the queries above for any sort the client requests, derives the tie-breaker, places nulls explicitly and checks every request, behind a small API.

**1. Register the columns clients may sort by.**

```kotlin
object Books : LongIdTable("books"), SortableTable {
    val title = varchar("title", 255)
    val price = integer("price")

    override val registry = sortFieldRegistry {
        field(title)
        field(price)
    }
}
```

The registry is an allowlist: a sort on any other field is rejected with an `InvalidSortException`.

**2. Read the page request.**

```kotlin
val pagination = Pagination()
val request = call.pageRequest(pagination)
```

`pageRequest` reads `limit`, `sort` and `cursor` parameters from a Ktor call. Outside Ktor, `pagination.normalizeRequest(...)` builds the same request from plain values. A cursor sent with a different sort is rejected with an `InvalidCursorException`.

**3. Page the query.**

```kotlin
val page = transaction {
    Books.selectAll()
        .paginated(pagination, request)
        .map { it.toBook() }
}
```

`page.items` holds the rows, and `page.nextCursor` goes to the client; it is `null` on the last page. When no tie-breaker can be derived, `paginated` fails instead of paging incorrectly.

Some queries, such as one over a table without a primary key, need the tie-breaker passed explicitly, as a list of columns:

```kotlin
query.paginated(pagination, request, tieBreaker = listOf(Logs.sequence))
```

## Benchmark

On deep pages, the plain cursor query can be slower than `OFFSET`. Some databases use the `OR` chain only as a filter: they read the index from its start, just like `OFFSET`, and also evaluate the condition on every row before the cursor. Others turn the chain into index ranges by themselves.

The structure of the condition allows a trick that changes this: a redundant bound on the first sort column, the *indexing equivalent logic* technique from [Use The Index, Luke](https://use-the-index-luke.com/sql/partial-results/fetch-next-page#sb-equivalent-logic):

```sql
WHERE (books.title <= 'Delta')
  AND ((books.title < 'Delta')
       OR ((books.title = 'Delta') AND (books.id < 4)))
```

The returned rows stay the same, but the database starts reading at the cursor instead of at the beginning of the index.

Kontinue applies it with one setting:

```kotlin
PaginationConfig(predicateMode = PredicateMode.FAST)
```

![Benchmark: OFFSET, Kontinue (Normal) and Kontinue (Fast)](images/benchmark.png)

*The deepest page of 1,000,000 rows sorted by title, 20 rows per page, median of 15 calls. Apple M1, each database in its default configuration, with an index that matches the sort.*

The gain is smaller when the first sort column has few distinct values, unless the database seeks on row values: there the bound covers the leading sort columns, as in `(books.title, books.id) <= ('Delta', 4)`. A nullable column takes part when its nulls come first.

## Limitations

A cursor only knows where the previous page ended, so there is no jumping to page N and there are no page numbers.

## Roadmap

- **Exposed DAO support.**
- **Backward pagination** with a previous-page cursor.
- **Sorting by expressions and aggregates,** such as `COUNT(*)`.

## Try it

```kotlin
dependencies {
    implementation("io.github.gerkiss.kontinue:kontinue-core:0.3.0")
    implementation("io.github.gerkiss.kontinue:kontinue-exposed:0.3.0")

    // optional: reads the page request from a Ktor call
    implementation("io.github.gerkiss.kontinue:kontinue-ktor:0.3.0")
}
```

Minimum versions: Kotlin 2.2.0, Exposed 1.0.0 and Ktor 3.0.0.

For complex examples, see the [`demo`](../demo) module. To measure on your own database, run the [`benchmark`](../benchmark) module.
