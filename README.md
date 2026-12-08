<p align="center">
  <img src="docs/logo.svg" alt="Kontinue" width="360">
</p>

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF.svg?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Exposed](https://img.shields.io/badge/Exposed-1.6.1-3E7CE0.svg)](https://github.com/JetBrains/Exposed)
[![Ktor](https://img.shields.io/badge/Ktor-3.6.2-087CFA.svg)](https://ktor.io)
[![Tests](https://img.shields.io/github/actions/workflow/status/gerkiss/Kontinue/ci.yml?branch=main&label=Tests)](https://github.com/gerkiss/Kontinue/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/license-Apache%202.0-blue.svg)](LICENSE)

**Kontinue is a Kotlin library for cursor (aka keyset) pagination.**

Pages stay stable while the data changes. Each page continues after the last row of the previous one: no `OFFSET`, no repeated or skipped rows.

Built on Exposed, with an optional Ktor module.

- ✅ **Unique ordering, usually derived for you** — from primary keys, join keys or the `GROUP BY`
- ✅ **Inner and outer joins, self-joins and grouped queries** — nullable sort fields included
- ✅ **Fast mode for deep pages** — optional; the database seeks straight to the cursor ([Benchmark](#benchmark))
- ✅ **Pluggable cursor format** — sign or encrypt it if you need to
- ✅ **Self-describing pages** — which sorts were applied, added or dropped
- ✅ **An allowlist of sort fields** — clients sort only by what you register

New to cursor pagination? Start with the [introduction](articles/INTRODUCTION.md).

## Table of contents

- [Installation](#installation)
  - [Minimum requirements](#minimum-requirements)
- [Getting started](#getting-started)
- [Configuration](#configuration)
- [Advanced usage](#advanced-usage)
  - [Qualify a name with its table](#qualify-a-name-with-its-table)
  - [Rename a sort field](#rename-a-sort-field)
  - [Choose the registries](#choose-the-registries)
    - [Implicit registries](#implicit-registries)
    - [Explicit registries](#explicit-registries)
  - [Tie-breaker](#tie-breaker)
    - [Implicit tie-breaker](#implicit-tie-breaker)
    - [Explicit tie-breaker](#explicit-tie-breaker)
  - [Sort by nullable fields](#sort-by-nullable-fields)
  - [Index the sort](#index-the-sort)
  - [Page metadata](#page-metadata)
  - [Map rows to DAO entities](#map-rows-to-dao-entities)
  - [Use Kontinue without Ktor](#use-kontinue-without-ktor)
- [Customization](#customization)
  - [Use another sort syntax](#use-another-sort-syntax)
  - [Change the cursor format](#change-the-cursor-format)
  - [Sort by columns of unsupported types](#sort-by-columns-of-unsupported-types)
- [Benchmark](#benchmark)
  - [Why the modes differ](#why-the-modes-differ)
- [Roadmap](#roadmap)
- [Feedback](#feedback)
- [Acknowledgements](#acknowledgements)
- [License](#license)

## Installation

```kotlin
dependencies {
    implementation("io.github.gerkiss.kontinue:kontinue-core:0.3.0")
    implementation("io.github.gerkiss.kontinue:kontinue-exposed:0.3.0")

    // optional: reads the page request from a Ktor call
    implementation("io.github.gerkiss.kontinue:kontinue-ktor:0.3.0")
}
```

<details>
<summary>Snapshots of the development version</summary>
<br>

Every commit on `main` is published to the Central Portal Snapshots repository.

```kotlin
repositories {
    mavenCentral()
    maven("https://central.sonatype.com/repository/maven-snapshots/") {
        content { includeGroup("io.github.gerkiss.kontinue") }
    }
}

dependencies {
    implementation("io.github.gerkiss.kontinue:kontinue-core:<version>-SNAPSHOT")
}
```

</details>

### Minimum requirements

|         | Version                         |
| ------- | ------------------------------- |
| JDK     | 17                              |
| Kotlin  | 2.2.0                           |
| Exposed | 1.0.0                           |
| Ktor    | 3.0.0, for `kontinue-ktor` only |

## Getting started

**1. Create a `Pagination` object.**

```kotlin
val pagination = Pagination()
```

The defaults work for most cases. Every option is listed under [Configuration](#configuration) and
[Customization](#customization).

Deep pages can run in Fast mode: [`predicateMode`](#predicatemode) turns it on, and
[Why the modes differ](#why-the-modes-differ) shows when it pays off.

**2. Declare what is sortable.**

```kotlin
object Books : LongIdTable("books"), SortableTable {
    val title = varchar("title", 255)

    override val registry = sortFieldRegistry {
        field(title)
    }
}
```

Add a `field(...)` for each column clients may sort by. Declare `registry` after the columns, and after
`primaryKey` if you override it.

**3. Read the page request in your Ktor route.**

```kotlin
val request = call.pageRequest(pagination)
```

It reads the `limit`, `sort` and `cursor` query parameters. Not using Ktor? See
[Use Kontinue without Ktor](#use-kontinue-without-ktor).

**4. Apply `paginated` to your query.**

```kotlin
val page = Books.selectAll().paginated(pagination, request)
```

Don't call `orderBy` yourself; Kontinue builds the `ORDER BY`.

**5. Take what you need from the `Page`.**

```kotlin
data class Page<T>(
    val items: List<T>,          // the rows of this page
    val nextCursor: String?,     // hand it to the client; null on the last page
    val metadata: PageMetadata
)
```

`metadata` describes how the requested sorts were handled; see [Page metadata](#page-metadata).

```kotlin
import io.github.gerkiss.kontinue.core.map

data class Book(val id: Long, val title: String)

val books: Page<Book> = page.map {
    Book(
        id = it[Books.id].value,
        title = it[Books.title]
    )
}
```

<details>
<summary>Show the generated SQL</summary>
<br>

The first page, two rows, sorted by title descending:

```http
GET /books?sort=title,desc&limit=2
```

```sql
SELECT books.id, books.title FROM books
ORDER BY books.title DESC, books.id DESC
LIMIT 3
```

Kontinue appended `books.id` as the [tie-breaker](#tie-breaker). The `LIMIT` is one more than the page
size, which shows whether there is a next page.

The next page sends the same parameters plus the previous response's `nextCursor`:

```http
GET /books?sort=title,desc&limit=2&cursor=eyJ2ZXJza...6IjMifV19
```

```sql
SELECT books.id, books.title FROM books
WHERE (books.title < 'Delta') OR ((books.title = 'Delta') AND (books.id < 3))
ORDER BY books.title DESC, books.id DESC
LIMIT 3
```

In [Fast mode](#predicatemode), a redundant bound at the cursor comes first. Where the database seeks on
row values, the bound is a row value:

```sql
SELECT books.id, books.title FROM books
WHERE ((books.title, books.id) <= ('Delta', 3)) AND ((books.title < 'Delta') OR ((books.title = 'Delta') AND (books.id < 3)))
ORDER BY books.title DESC, books.id DESC
LIMIT 3
```

Elsewhere, it is a bound on the first column, Markus Winand's
[*indexing equivalent logic*](https://use-the-index-luke.com/sql/partial-results/fetch-next-page#sb-equivalent-logic):

```sql
SELECT books.id, books.title FROM books
WHERE (books.title <= 'Delta') AND ((books.title < 'Delta') OR ((books.title = 'Delta') AND (books.id < 3)))
ORDER BY books.title DESC, books.id DESC
LIMIT 3
```

For a nullable field, such as `price`, the [null rows](#sort-by-nullable-fields) are placed explicitly:

```sql
SELECT books.id, books.title, books.price FROM books
ORDER BY books.price DESC NULLS LAST, books.id DESC
LIMIT 3
```

*The SQL is shown with inlined values; at runtime they're bound parameters.*

</details>

## Configuration

Set the options in a `PaginationConfig` and pass it to `Pagination`:

```kotlin
val pagination = Pagination(
    config = PaginationConfig(
        maxPageSize = 50,
        defaultSortDirection = SortDirection.DESC,
        // ...
    )
)
```

### `defaultPageSize`

The page size used when a request has no `limit`. If `null`, `maxPageSize` is used.

**Values:** `1 … maxPageSize`, or `null`.

> [!NOTE]
> **Default value:** `null`

### `maxPageSize`

The largest page size a client can request. A larger `limit` is silently capped to this value.

**Values:** `1 … Int.MAX_VALUE − 1`.

> [!NOTE]
> **Default value:** `100`

### `defaultSortDirection`

The direction of a sort that doesn't specify one, like `?sort=title`. A [tie-breaker](#tie-breaker)
column declared without one follows the sort before it, and takes this direction only when there is none.

**Values:** `ASC`, `DESC`.

> [!NOTE]
> **Default value:** `SortDirection.ASC`

### `nullableSortFieldPolicy`

Whether clients can sort by a nullable field, including one on the optional side of an outer join.
Registering one is allowed either way.

**Values:**

- `ALLOW` — the sort is applied, with nulls placed according to `nullSortOrder`.
- `ERROR` — the request is rejected with an `InvalidSortException`.

> [!NOTE]
> **Default value:** `NullableSortFieldPolicy.ALLOW`

### `nullSortOrder`

Where rows with a null sort value are placed, in both directions.

**Values:**

- `NULLS_LAST` — after all non-null values.
- `NULLS_FIRST` — before all non-null values.

> [!NOTE]
> **Default value:** `NullSortOrder.NULLS_LAST`

### `duplicateSortPolicy`

What happens when a request sorts by the same field twice. `title` and `books.title` count as the same
field. The examples below use `?sort=title,asc&sort=books.title,desc`.

**Values:**

- `ERROR` — the request is rejected with an `InvalidSortException`.
- `FIRST_WINS` — sorts by `books.title` ascending; the other sort is listed in
  [`metadata.duplicateSorts`](#page-metadata).
- `LAST_WINS` — sorts by `books.title` descending; the other sort is listed in
  `metadata.duplicateSorts`.

> [!NOTE]
> **Default value:** `DuplicateSortPolicy.ERROR`

### `unsupportedSortFieldPolicy`

What happens when a request sorts by a field you haven't registered.

**Values:**

- `ERROR` — the request is rejected with an `InvalidSortException`.
- `IGNORE` — the sort is skipped and listed in [`metadata.ignoredSorts`](#page-metadata) exactly as the
  client sent it. The page and its cursor work as usual.

> [!NOTE]
> **Default value:** `UnsupportedSortFieldPolicy.ERROR`

### `unlimitedPageSizePolicy`

Whether `?limit=0` may request all rows at once.

**Values:**

- `ERROR` — the request is rejected with an `InvalidPageSizeException`.
- `ALLOW` — all remaining rows are returned as a single page, and `nextCursor` is `null`.

> [!NOTE]
> **Default value:** `UnlimitedPageSizePolicy.ERROR`

### `predicateMode`

How Kontinue writes the condition that continues from a cursor. Both modes return the same rows; the
[Benchmark](#benchmark) compares their speed and [explains the difference](#why-the-modes-differ).

**Values:**

- `NORMAL` — the cursor's condition only.
- `FAST` — the cursor's condition, led by a redundant bound at the cursor's position that the database
  can seek on: `books.title >= 'Delta'`, or `(books.title, books.id) >= ('Delta', 3)` where it seeks on
  row values. A nullable field takes part when the cursor is on a value and
  [`nullSortOrder`](#nullsortorder) is `NULLS_FIRST`.

> [!NOTE]
> **Default value:** `PredicateMode.NORMAL`

### `cursorVersion`

A version number stamped into every cursor. A cursor with any other version is rejected with an
`InvalidCursorException`, so raising it invalidates every cursor issued so far.

> [!NOTE]
> **Default value:** `1`

## Advanced usage

### Qualify a name with its table

When two joined tables have a sort field with the same name, prefix the field with its table name to
pick one:

```kotlin
Books
    .join(Authors, JoinType.INNER, Books.authorId, Authors.id)
    .selectAll()
    .paginated(pagination, request)
```

```http
GET /books?sort=books.id
GET /books?sort=authors.id
```

An unqualified `id` resolves to `books.id`, the first table in the join.

### Rename a sort field

To expose a field under a name of your own, pass `name`:

```kotlin
object Authors : LongIdTable("authors"), SortableTable {
    val name = varchar("name", 255)

    override val registry = sortFieldRegistry {
        field(name, name = "author_name")
    }
}
```

The qualified form uses the new name too:

```http
GET /authors?sort=author_name
GET /authors?sort=authors.author_name
```

### Choose the registries

`paginated` accepts sorts only on fields registered for the query. The overloads differ in where those
registries come from; each also takes an optional `tieBreaker` (see [Tie-breaker](#tie-breaker)).

> [!IMPORTANT]
> An unqualified name resolves to the first registry that contains it. A qualified name always resolves
> to its own table.

#### Implicit registries

By default, `paginated` collects the registries from the query itself:

```kotlin
query.paginated(pagination, request)
```

Each `SortableTable` in the query contributes its registry, in join order. An aliased table contributes
a copy named after the alias. Tables without a registry contribute no sort fields.

#### Explicit registries

To set the priority yourself, pass the tables:

```kotlin
query.paginated(pagination, tables = listOf(Books, Authors), request)
```

An unqualified name then resolves to the first table in the list, regardless of join order.

To combine fields from several tables under names of your own, build a registry:

```kotlin
val searchRegistry = Books.sortFieldRegistry {
    field(Books.title, name = "caption")
    field(Authors.name, name = "author")
    tieBreaker(Books.id)
}

query.paginated(pagination, registries = listOf(searchRegistry), request)
```

Clients can then sort by `caption` and `author`.

### Tie-breaker

A tie-breaker is the set of columns that makes the order unique, so a cursor always points between two
exact rows.

> [!IMPORTANT]
> The tie-breaker depends on the query, not only the table: a join or a `GROUP BY` changes what makes a
> row unique.

Kontinue usually derives it for you. When it can't, you pass it yourself.

#### Implicit tie-breaker

Kontinue derives the tie-breaker from:

- **a single table** — its primary key, composite keys included;
- **a join** — the keys of the joined tables, except a table joined on its whole key, like a book's
  author;
- **a grouped query** — its `GROUP BY` columns.

A self-join from the `demo/` module pairs each book with the other books by the same author, so
`books.id` alone isn't unique:

```kotlin
val otherBooks = Books.alias("other_books")

Books
    .join(otherBooks, JoinType.INNER, Books.authorId, otherBooks[Books.authorId])
    .select(Books.id, Books.title, Books.authorId, otherBooks[Books.id], otherBooks[Books.title])
    .andWhere { Books.id neq otherBooks[Books.id] }
    .paginated(pagination, request)
```

```http
GET /books?sort=other_books.title,desc&sort=books.title
```

Kontinue orders by the ids of both sides; there's nothing to declare.

A grouped query over joined tables, also from the `demo/` module:

```kotlin
Books
    .join(Authors, JoinType.INNER, Books.authorId, Authors.id)
    .join(Reviews, JoinType.LEFT, Books.id, Reviews.bookId)
    .select(Books.id, Books.title, Books.price, Authors.name, Reviews.id.count(), Reviews.rating.avg())
    .groupBy(Books.id, Books.title, Books.price, Authors.name)
    .paginated(pagination, request)
```

```http
GET /books?sort=price,desc&sort=title
```

Here the tie-breaker comes from the `GROUP BY`: the book's id and the author's name. `price` is
nullable and [still pages correctly](#sort-by-nullable-fields). The count and the average are selected but not sortable (see
[Roadmap](#roadmap)).

#### Explicit tie-breaker

**You must** pass one when Kontinue can't derive it; it fails instead of paging incorrectly:

- a table has no primary key — declare it on the table;
- a joined table has no registry — pass it at the call;
- the query groups by a column that isn't registered as a sort field — register it, or pass it at the
  call.

**You should** pass one when fewer columns are enough but the join doesn't show it: a condition written
as an expression, or a join on a unique column that isn't the key. Passing the key that is enough gives
a shorter `ORDER BY` and a shorter cursor.

**On the table**, when the same holds for every query. An audit log without a primary key:

```kotlin
object AuditLog : Table("audit_log"), SortableTable {
    val occurredAt = timestamp("occurred_at")
    val sequence = long("sequence")

    override val registry = sortFieldRegistry {
        tieBreaker(occurredAt, SortDirection.DESC)
        tieBreaker(sequence)
    }
}
```

`tieBreaker` registers the column as a sort field and adds it to the tie-breaker. A column without a
direction, like `sequence`, follows the sort before it, here `occurredAt`.

**At the call**, when it holds for this query only:

```kotlin
Books
    .join(Authors, JoinType.INNER, additionalConstraint = { Books.authorId eq Authors.id })
    .selectAll()
    .paginated(pagination, request, tieBreaker = listOf(Books.id))
```

It replaces the implicit tie-breaker. Each column must be a registered sort field, selected by the
query, and declared non-nullable.

> [!WARNING]
> Kontinue doesn't check that the columns you pass make every row unique. If they don't, pages skip or
> repeat rows.

### Sort by nullable fields

Clients can sort by nullable fields. To reject those sorts, set
[`nullableSortFieldPolicy`](#nullablesortfieldpolicy) to `ERROR`.

A field on the optional side of a `LEFT`, `RIGHT` or `FULL` join is nullable too: a row without a
match holds null in it.

[`nullSortOrder`](#nullsortorder) puts the null rows first or last, and the `ORDER BY` says so:

```sql
ORDER BY books.price DESC NULLS LAST, books.id DESC
```

A cursor's condition, such as `books.price < 8.0`, is never true for a null, so on its own it would stop
before the null rows. Kontinue adds them where they belong:

```sql
WHERE (books.price < 8.0) OR (books.price IS NULL) OR ((books.price = 8.0) AND (books.id < 3))
```

### Index the sort

An index keeps some columns of a table in a fixed order, the way a phone book keeps names in
alphabetical order. When that order is the order of the page, the database jumps to the cursor and
reads the next rows. When it isn't, the database sorts every matching row first, for every page.

**The rule: index the columns of the `ORDER BY`, in the same order.** Kontinue's `ORDER BY` is the
client's sort followed by the [tie-breaker](#tie-breaker), here the primary key `id`:

| Request | `ORDER BY` | Index |
| --- | --- | --- |
| `sort=title` | `title, id` | `(title, id)` |
| `sort=title,desc` | `title DESC, id DESC` | `(title, id)`, read backwards |
| `sort=published_date,desc&sort=title` | `published_date DESC, title, id` | `(published_date DESC, title, id)` |
| no `sort` | `id` | the primary key |

```sql
CREATE INDEX books_title ON books (title, id);
CREATE INDEX books_published_title ON books (published_date DESC, title, id);
```

When every column runs the same way, one index serves both directions. When the directions are mixed,
the index spells them out.

**One index per sort.** `(title, id)` doesn't help `sort=price`. Every registered field is a sort clients
can send, so register the fields you index.

**A filter with `=` goes first.** The books of one author, `WHERE author_id = 42`, sorted by title:

```sql
CREATE INDEX books_author_title ON books (author_id, title, id);
```

Each author's books sit together in this index, already sorted by title, like a phone book for each
city.

**Any other filter stays out**, such as `price > 10` or `title LIKE 'A%'`. The index stays
`(title, id)`, and the database skips the rows that don't match as it reads. With `price` first, the
index would list the books by price, not by title.

**A nullable field** places its nulls the way [`nullSortOrder`](#nullsortorder) does. For
`sort=price,desc` with nulls last:

```sql
CREATE INDEX books_price ON books (price DESC NULLS LAST, id DESC);
```

**In a join**, the index goes on the table the `ORDER BY` reads. Reviews with their book, sorted by
`reviews.rating`, are ordered by `reviews.rating, reviews.id`, so `(rating, id)` on `reviews` serves
them. When the `ORDER BY` takes columns from two tables, no index can follow it, and the database
sorts.

**Deep pages** need [Fast mode](#predicatemode) on some databases as well; see
[Why the modes differ](#why-the-modes-differ).

### Page metadata

`PageMetadata` describes how each requested sort was handled, and what Kontinue added:

```kotlin
data class PageMetadata(
    val appliedSorts: List<SortSpec>,
    val addedSorts: List<SortSpec>,
    val removedSorts: List<SortSpec>,
    val ignoredSorts: List<SortSpec>,
    val duplicateSorts: List<SortSpec>
)
```

**`appliedSorts`**

The sorts the query was actually ordered by, in order.

**`addedSorts`**

The [tie-breaker](#tie-breaker) sorts Kontinue added because the request didn't include them.

**`removedSorts`**

Requested sorts that come after the tie-breaker. They can't change the order, so they're dropped.

**`ignoredSorts`**

Requested sorts on fields that aren't sortable, when
[`unsupportedSortFieldPolicy`](#unsupportedsortfieldpolicy) is `IGNORE`.

**`duplicateSorts`**

The sorts that lost when a field was requested twice and [`duplicateSortPolicy`](#duplicatesortpolicy)
is `FIRST_WINS` or `LAST_WINS`.

Sorts are reported by their [qualified name](#qualify-a-name-with-its-table), like `books.title`,
except in `ignoredSorts`, which keeps the name as the client sent it.

> [!NOTE]
> Together they account for the whole request:
>
> ```
> requested = (appliedSorts − addedSorts) + removedSorts + ignoredSorts + duplicateSorts
> ```

> [!WARNING]
> Each entry in `appliedSorts` carries the cursor's boundary value in `pivotValue`. Don't send
> `appliedSorts` to clients as is.

### Map rows to DAO entities

There's no dedicated DAO support yet (see [Roadmap](#roadmap)), but you can wrap the rows yourself:

```kotlin
import io.github.gerkiss.kontinue.core.map

object Books : LongIdTable("books"), SortableTable {
    val title = varchar("title", 255)

    override val registry = sortFieldRegistry {
        field(title)
    }
}

class BookEntity(id: EntityID<Long>) : LongEntity(id) {
    companion object : LongEntityClass<BookEntity>(Books)

    var title by Books.title
}

val page = Books.selectAll()
    .paginated(pagination, request)
    .map { BookEntity.wrapRow(it) }
```

### Use Kontinue without Ktor

Without Ktor, build the request with `normalizeRequest`. Here the repository fixes the sort, and only
the cursor comes from the caller:

```kotlin
import io.github.gerkiss.kontinue.core.map

class PostRepository(private val pagination: Pagination) {

    fun newest(cursor: String?, pageSize: Int): Page<Post> = transaction {
        // A RawPageRequest through normalizeRequest, on purpose: it validates the incoming cursor
        // and rejects a forged, stale or mismatched one.
        val request = pagination.normalizeRequest(
            RawPageRequest(
                pageSize = pageSize.toString(),
                cursor = cursor,
                sorts = listOf("created_at,desc")
            )
        )

        Posts.selectAll()
            .paginated(pagination, request)
            .map { it.toPost() }
    }
}
```

## Customization

### Use another sort syntax

By default, sorts are parsed as `field` and `field,direction`. To read another syntax, implement your
own `SortParser`:

```kotlin
object PrefixSortParser : SortParser {
    override fun parse(config: PaginationConfig, rawSorts: List<String>): List<SortSpec> =
        rawSorts.flatMap { it.split(",") }.filter { it.isNotBlank() }.map { raw ->
            if (raw.startsWith("-")) SortSpec(raw.drop(1), SortDirection.DESC)
            else SortSpec(raw, config.defaultSortDirection)
        }
}
```

Pass it to `Pagination`:

```kotlin
val pagination = Pagination(
    sortParser = PrefixSortParser
)
```

With it, `GET /books?sort=-created_at,title` sorts by `created_at` descending, then `title` ascending.

### Change the cursor format

By default, a cursor is URL-safe Base64-encoded JSON: the version and, for each sort, the field, the
direction and the last row's value. It's neither encrypted nor signed, so clients can read and modify
it.

To use another format, or to encrypt or sign the token, implement your own `SortCursorSerializer`:

```kotlin
class MyCursorSerializer : SortCursorSerializer {
    override fun serialize(cursor: SortCursor): String {
        // the token the client receives
    }

    override fun deserialize(token: String): SortCursor? {
        // null for a token it can't read
    }
}
```

Pass it to `Pagination`:

```kotlin
val pagination = Pagination(
    cursorSerializer = MyCursorSerializer()
)
```

To build on the default format, wrap `DefaultSortCursorSerializer`.

### Sort by columns of unsupported types

Kontinue stores sort values in the cursor as text. For a column type it doesn't know, implement a
`SortCursorValueCodec` and pass it to the field.

A value class with a custom column type:

```kotlin
@JvmInline
value class Money(val cents: Long) : Comparable<Money> {
    override fun compareTo(other: Money): Int = cents.compareTo(other.cents)
}

object MoneyCodec : SortCursorValueCodec<Money> {
    override fun encode(value: Money): String = value.cents.toString()
    override fun decode(raw: String): Money = Money(raw.toLong())
}

object Products : LongIdTable("products"), SortableTable {
    val price = registerColumn<Money>("price", MoneyColumnType())

    override val registry = sortFieldRegistry {
        field(price, valueCodec = MoneyCodec)
    }
}
```

An enum mapped with Exposed's `customEnumeration`:

```kotlin
enum class Status { DRAFT, PUBLISHED }

object StatusCodec : SortCursorValueCodec<Status> {
    override fun encode(value: Status): String = value.name
    override fun decode(raw: String): Status = Status.valueOf(raw)
}

object Posts : LongIdTable("posts"), SortableTable {
    val status = customEnumeration(...)

    override val registry = sortFieldRegistry {
        field(status, valueCodec = StatusCodec)
    }
}
```

> [!NOTE]
> Columns declared with Exposed's `enumeration` and `enumerationByName` are supported out of the box.

## Benchmark

The time to fetch one page deep into a table of 1,000,000 rows, 20 rows per page, in milliseconds (the
median of 15 calls): with `OFFSET`, and with Kontinue in Normal and Fast mode. Each database ran in its
default configuration on an Apple M1 with 16 GB of RAM, with an index that matches the sort:

| Database | Sorted by | Page | `OFFSET` | Normal mode | Fast mode |
| --- | --- | ---: | ---: | ---: | ---: |
| H2 2.5.252 | title, ascending | 50,000 | 29.8 | 61.7 | 0.26 |
| H2 2.5.252 | title, descending | 50,000 | 74.5 | 122.8 | 0.11 |
| H2 2.5.252 | a column with three values, ascending | 30,001 | 20.4 | 44.9 | 28.1 |
| H2 2.5.252 | a column with three values, descending | 30,001 | 30.7 | 57.3 | 31.0 |
| PostgreSQL 17.12 | title, ascending | 50,000 | 41.3 | 72.9 | 0.29 |
| PostgreSQL 17.12 | title, descending | 50,000 | 41.3 | 72.7 | 0.33 |
| PostgreSQL 17.12 | a column with three values, ascending | 30,001 | 23.2 | 46.3 | 0.41 |
| PostgreSQL 17.12 | a column with three values, descending | 30,001 | 23.6 | 47.1 | 0.36 |
| MySQL 8.4.9 | title, ascending | 50,000 | 88.7 | 1.1 | 0.45 |
| MySQL 8.4.9 | title, descending | 50,000 | 135.9 | 0.57 | 0.52 |
| MySQL 8.4.9 | a column with three values, ascending | 30,001 | 49.9 | 0.72 | 0.67 |
| MySQL 8.4.9 | a column with three values, descending | 30,001 | 93.0 | 0.88 | 0.92 |
| SQLite 3.54.1 | title, ascending | 50,000 | 14.9 | 0.06 | 0.06 |
| SQLite 3.54.1 | title, descending | 50,000 | 15.7 | 0.05 | 0.05 |
| SQLite 3.54.1 | a column with three values, ascending | 30,001 | 7.0 | 30.2 | 0.05 |
| SQLite 3.54.1 | a column with three values, descending | 30,001 | 7.4 | 30.2 | 0.05 |

Sorted by a nullable title, a fifth of the rows null:

| Database | Sorted by | Page | `OFFSET` | Normal mode | Fast mode |
| --- | --- | ---: | ---: | ---: | ---: |
| H2 2.5.252 | nullable title, ascending, nulls last | 39,501 (values) | 35.7 | 81.4 | 81.3 |
| H2 2.5.252 | nullable title, ascending, nulls last | 50,000 (nulls) | 46.9 | 0.06 | 0.06 |
| H2 2.5.252 | nullable title, ascending, nulls first | 9,501 (nulls) | 7.6 | 28.0 | 27.9 |
| H2 2.5.252 | nullable title, ascending, nulls first | 50,000 (values) | 44.3 | 96.4 | 0.06 |
| PostgreSQL 17.12 | nullable title, ascending, nulls last | 39,501 (values) | 31.4 | 60.3 | 60.3 |
| PostgreSQL 17.12 | nullable title, ascending, nulls last | 50,000 (nulls) | 38.8 | 0.32 | 0.28 |
| PostgreSQL 17.12 | nullable title, ascending, nulls first | 9,501 (nulls) | 6.7 | 10.0 | 10.0 |
| PostgreSQL 17.12 | nullable title, ascending, nulls first | 50,000 (values) | 38.8 | 67.5 | 0.21 |
| MySQL 8.4.9 | nullable title, ascending, nulls last | 39,501 (values) | 324.5 | 35.5 | 35.5 |
| MySQL 8.4.9 | nullable title, ascending, nulls last | 50,000 (nulls) | 330.9 | 0.51 | 0.47 |
| MySQL 8.4.9 | nullable title, ascending, nulls first | 9,501 (nulls) | 15.5 | 0.68 | 0.74 |
| MySQL 8.4.9 | nullable title, ascending, nulls first | 50,000 (values) | 88.0 | 0.63 | 0.52 |
| SQLite 3.54.1 | nullable title, ascending, nulls last | 39,501 (values) | 15.4 | 51.6 | 51.6 |
| SQLite 3.54.1 | nullable title, ascending, nulls last | 50,000 (nulls) | 20.1 | 0.03 | 0.03 |
| SQLite 3.54.1 | nullable title, ascending, nulls first | 9,501 (nulls) | 2.1 | 7.5 | 7.5 |
| SQLite 3.54.1 | nullable title, ascending, nulls first | 50,000 (values) | 14.4 | 0.04 | 0.05 |

With the nulls last, Fast mode puts no bound on a nullable column, so its pages among the values take
as long as in Normal mode.

Absolute times depend on the machine: compare the modes within a row, not the databases with each other.
To run it on your own databases:

```bash
./gradlew :benchmark:run
```

Enable the databases in `benchmark/benchmark.properties`; H2 and SQLite need no setup. The run creates
its own tables and drops them afterwards, so point it at an empty database.

Every scenario at every measured page: [docs/BENCHMARK.md](docs/BENCHMARK.md).

### Why the modes differ

Kontinue turns the cursor into a condition on the sort columns. With two or more columns that condition
is a chain of `OR`s, and some databases use it only as a filter (PostgreSQL, H2, SQLite): they read the
index from its start and discard every row before the cursor. Others turn the chain into index ranges by
themselves (MySQL), so Normal mode is already fast there.

Fast mode puts a redundant bound at the cursor's position in front of the chain, such as
`books.title <= 'Delta'`. The chain already implies it, so the rows don't change, but a plain bound is
something every database can seek on: the index range scan starts at the cursor instead of at the
beginning. This is the *indexing equivalent logic* technique from Markus Winand's
[*Use The Index, Luke*](https://use-the-index-luke.com/sql/partial-results/fetch-next-page#sb-equivalent-logic).

A bound on one column starts the scan at the first row holding the cursor's value. When that column
has few distinct values, as in the three-value rows, the rest of that group is still read and filtered.
Where the database seeks on row values (PostgreSQL, SQLite), the bound spans the following columns as
well, `(status, id) >= ('B', 600001)`, and the scan starts at the cursor's own row. A row value compares
in one direction, so the bound ends at the first column sorted the other way.

## Roadmap

- [ ] Exposed DAO support
- [ ] Backward pagination (previous-page cursor)
- [ ] Sorting by expressions and aggregates

## Feedback

Issues, suggestions and pull requests are welcome.

## Acknowledgements

- Kontinue was inspired by [exposed-pagination](https://github.com/perracodex/exposed-pagination).
- Fast mode is the *indexing equivalent logic* technique from Markus Winand's
  [*Use The Index, Luke*](https://use-the-index-luke.com/sql/partial-results/fetch-next-page#sb-equivalent-logic).

## License

Apache 2.0. See [LICENSE](LICENSE).
