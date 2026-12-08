# Benchmark

Every scenario of the [benchmark module](../benchmark) at every page it measures. The time to fetch one
page from a table of 1,000,000 rows, 20 rows per page, in milliseconds (the median of 15 calls after 5
warm-up calls): with `OFFSET`, and with Kontinue in Normal and Fast mode. Each database ran in its
default configuration on an Apple M1 with 16 GB of RAM, with an index that matches the sort. Every
scenario runs on freshly loaded tables, which PostgreSQL vacuums before the timing starts.

Next to each time, how the database read the page, as its plan for the query shows:

- `seek`: jumps into the index at the cursor and reads on in order.
- `partial seek`: jumps into the index at the cursor's first sort value and reads on in order, skipping
  the rows of that value before the cursor.
- `scan`: reads the index in order from its start, skipping the rows before the page.
- `sort`: sorts the rows.

A fifth of the rows is null in the nullable scenarios. These pages fall among the nulls, every other
page among the values:

| Scenario | Pages among the nulls |
| --- | --- |
| Nullable title, nulls first | 1,001 and 9,501 |
| Nullable title, nulls last | 40,501 and 50,000 |
| Nullable column with four values, nulls first | 1,001 |

To run it on your own databases:

```bash
./gradlew :benchmark:run
```

## H2 2.5.252

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.4 scan | 2.5 scan | 0.54 partial seek |
| 10,001 | 6.6 scan | 13.0 scan | 0.37 partial seek |
| 50,000 | 29.8 scan | 61.7 scan | 0.26 partial seek |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 4.0 scan | 2.1 scan | 0.46 partial seek |
| 10,001 | 36.5 scan | 12.9 scan | 0.28 partial seek |
| 50,000 | 178.7 scan | 59.6 scan | 0.22 partial seek |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.91 scan | 1.9 scan | 0.16 partial seek |
| 10,001 | 24.2 scan | 38.3 scan | 0.15 partial seek |
| 50,000 | 74.5 scan | 122.8 scan | 0.11 partial seek |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.69 scan | 1.8 scan | 2.1 partial seek |
| 10,001 | 6.7 scan | 16.6 scan | 20.7 partial seek |
| 30,001 | 20.4 scan | 44.9 scan | 28.1 partial seek |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.65 scan | 2.0 scan | 2.7 partial seek |
| 10,001 | 13.0 scan | 24.2 scan | 28.4 partial seek |
| 30,001 | 30.7 scan | 57.3 scan | 31.0 partial seek |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.66 scan | 1.9 scan | 2.0 scan |
| 9,501 | 7.8 scan | 18.5 scan | 18.6 scan |
| 25,001 | 20.1 scan | 47.8 scan | 47.9 scan |
| 39,501 | 35.7 scan | 81.4 scan | 81.3 scan |
| 40,501 | 37.2 scan | 0.09 seek | 0.07 seek |
| 50,000 | 46.9 scan | 0.06 seek | 0.06 seek |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.66 scan | 1.2 scan | 1.2 scan |
| 9,501 | 7.6 scan | 28.0 scan | 27.9 scan |
| 25,001 | 20.7 scan | 52.7 scan | 0.07 partial seek |
| 39,501 | 32.8 scan | 74.9 scan | 0.07 partial seek |
| 40,501 | 33.4 scan | 76.7 scan | 0.07 partial seek |
| 50,000 | 44.3 scan | 96.4 scan | 0.06 partial seek |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.68 scan | 2.1 scan | 2.1 scan |
| 9,501 | 14.3 scan | 26.8 scan | 27.5 scan |
| 25,001 | 27.5 scan | 57.3 scan | 57.2 scan |
| 39,501 | 38.5 scan | 84.9 scan | 70.0 scan |
| 40,501 | 26.6 scan | 0.05 seek | 0.05 seek |
| 50,000 | 32.6 scan | 0.05 seek | 0.05 seek |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.68 scan | 1.3 scan | 1.3 scan |
| 9,501 | 9.0 scan | 19.1 scan | 19.0 scan |
| 25,001 | 29.3 scan | 54.0 scan | 0.06 partial seek |
| 39,501 | 41.5 scan | 77.1 scan | 0.06 partial seek |
| 40,501 | 42.1 scan | 78.8 scan | 0.07 partial seek |
| 50,000 | 49.8 scan | 94.0 scan | 0.06 partial seek |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.71 scan | 1.2 scan | 1.2 scan |
| 15,001 | 15.7 scan | 34.2 scan | 13.7 partial seek |
| 35,001 | 38.3 scan | 78.8 scan | 13.7 partial seek |

## PostgreSQL 17.12

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.4 scan | 1.7 scan | 0.26 seek |
| 10,001 | 8.1 scan | 14.2 scan | 0.42 seek |
| 50,000 | 41.3 scan | 72.9 scan | 0.29 seek |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 10.6 scan | 2.2 scan | 0.28 seek |
| 10,001 | 76.7 scan | 14.6 scan | 0.42 seek |
| 50,000 | 347.4 sort | 73.0 scan | 0.56 seek |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.1 scan | 1.7 scan | 0.15 seek |
| 10,001 | 8.0 scan | 14.5 scan | 0.42 seek |
| 50,000 | 41.3 scan | 72.7 scan | 0.33 seek |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.2 scan | 2.4 scan | 0.18 seek |
| 10,001 | 7.8 scan | 16.6 scan | 0.35 seek |
| 30,001 | 23.2 scan | 46.3 scan | 0.41 seek |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.0 scan | 2.1 scan | 0.39 seek |
| 10,001 | 7.8 scan | 16.7 scan | 0.39 seek |
| 30,001 | 23.6 scan | 47.1 scan | 0.36 seek |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.0 scan | 1.7 scan | 1.6 scan |
| 9,501 | 7.4 scan | 14.5 scan | 14.6 scan |
| 25,001 | 19.8 scan | 38.4 scan | 39.7 scan |
| 39,501 | 31.4 scan | 60.3 scan | 60.3 scan |
| 40,501 | 32.1 scan | 0.39 seek | 0.24 seek |
| 50,000 | 38.8 scan | 0.32 seek | 0.28 seek |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.97 scan | 1.5 scan | 1.6 scan |
| 9,501 | 6.7 scan | 10.0 scan | 10.0 scan |
| 25,001 | 18.9 scan | 32.4 scan | 0.36 seek |
| 39,501 | 30.5 scan | 52.8 scan | 0.39 seek |
| 40,501 | 31.3 scan | 54.2 scan | 0.42 seek |
| 50,000 | 38.8 scan | 67.5 scan | 0.21 seek |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.1 scan | 2.1 scan | 1.9 scan |
| 9,501 | 7.3 scan | 14.6 scan | 14.4 scan |
| 25,001 | 19.7 scan | 38.3 scan | 38.6 scan |
| 39,501 | 31.4 scan | 60.4 scan | 60.4 scan |
| 40,501 | 32.0 scan | 0.29 seek | 0.20 seek |
| 50,000 | 38.7 scan | 0.31 seek | 0.27 seek |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.0 scan | 1.5 scan | 1.5 scan |
| 9,501 | 6.7 scan | 10.0 scan | 9.9 scan |
| 25,001 | 18.9 scan | 32.3 scan | 0.34 seek |
| 39,501 | 30.5 scan | 52.9 scan | 0.36 seek |
| 40,501 | 31.3 scan | 54.3 scan | 0.43 seek |
| 50,000 | 38.7 scan | 67.6 scan | 0.30 seek |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.98 scan | 1.5 scan | 1.2 scan |
| 15,001 | 10.8 scan | 19.4 scan | 0.34 seek |
| 35,001 | 26.4 scan | 49.3 scan | 0.34 seek |

## MySQL 8.4.9

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.7 scan | 0.66 seek | 0.56 seek |
| 10,001 | 19.2 scan | 1.3 seek | 0.63 seek |
| 50,000 | 88.7 scan | 1.1 seek | 0.45 seek |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 16.2 scan | 1.3 seek | 0.57 seek |
| 10,001 | 145.7 scan | 1.2 seek | 0.56 seek |
| 50,000 | 733.9 scan | 0.75 seek | 0.61 seek |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 3.1 scan | 0.42 seek | 0.41 seek |
| 10,001 | 27.8 scan | 0.90 seek | 0.63 seek |
| 50,000 | 135.9 scan | 0.57 seek | 0.52 seek |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.0 scan | 3.9 scan | 4.5 scan |
| 10,001 | 17.0 scan | 0.75 seek | 0.61 seek |
| 30,001 | 49.9 scan | 0.72 seek | 0.67 seek |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 3.9 scan | 5.7 scan | 6.3 scan |
| 10,001 | 31.6 scan | 0.69 seek | 0.61 seek |
| 30,001 | 93.0 scan | 0.88 seek | 0.92 seek |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 235.7 sort | 199.7 sort | 199.7 sort |
| 9,501 | 284.5 sort | 198.5 sort | 198.5 sort |
| 25,001 | 307.5 sort | 195.9 sort | 195.9 sort |
| 39,501 | 324.5 sort | 35.5 sort | 35.5 sort |
| 40,501 | 325.0 sort | 31.6 sort | 31.5 sort |
| 50,000 | 330.9 sort | 0.51 sort | 0.47 sort |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.4 scan | 0.76 seek | 0.54 seek |
| 9,501 | 15.5 scan | 0.68 seek | 0.74 seek |
| 25,001 | 43.3 scan | 0.84 seek | 0.67 seek |
| 39,501 | 69.4 scan | 0.70 seek | 0.60 seek |
| 40,501 | 71.2 scan | 0.75 seek | 0.58 seek |
| 50,000 | 88.0 scan | 0.63 seek | 0.52 seek |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.4 scan | 0.50 seek | 0.49 seek |
| 9,501 | 17.6 scan | 0.79 seek | 0.71 seek |
| 25,001 | 45.6 scan | 0.75 seek | 0.53 seek |
| 39,501 | 71.5 scan | 0.73 seek | 0.74 seek |
| 40,501 | 73.2 scan | 28.9 sort | 28.8 sort |
| 50,000 | 88.0 scan | 0.55 sort | 0.43 sort |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 244.5 sort | 174.4 sort | 174.4 sort |
| 9,501 | 284.9 sort | 153.3 sort | 153.4 sort |
| 25,001 | 310.2 sort | 118.6 sort | 153.6 sort |
| 39,501 | 329.8 sort | 50.5 sort | 65.6 sort |
| 40,501 | 331.7 sort | 46.1 sort | 59.7 sort |
| 50,000 | 343.0 sort | 0.73 sort | 0.47 sort |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.2 scan | 0.58 seek | 0.50 seek |
| 15,001 | 24.8 scan | 0.72 seek | 0.75 seek |
| 35,001 | 59.3 scan | 0.60 seek | 0.52 seek |

## SQLite 3.54.1

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.27 scan | 1.0 scan | 0.07 seek |
| 10,001 | 2.7 scan | 10.1 scan | 0.07 seek |
| 50,000 | 14.9 scan | 0.06 sort | 0.06 seek |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 3.7 scan | 1.1 scan | 0.10 seek |
| 10,001 | 38.0 scan | 10.1 scan | 0.09 seek |
| 50,000 | 192.0 scan | 0.08 sort | 0.08 seek |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.23 scan | 0.98 scan | 0.05 seek |
| 10,001 | 2.9 scan | 10.2 scan | 0.05 seek |
| 50,000 | 15.7 scan | 0.05 sort | 0.05 seek |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.21 scan | 1.1 scan | 0.05 seek |
| 10,001 | 2.3 scan | 11.2 scan | 0.06 seek |
| 30,001 | 7.0 scan | 30.2 scan | 0.05 seek |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.23 scan | 1.1 scan | 0.05 seek |
| 10,001 | 2.4 scan | 11.2 scan | 0.05 seek |
| 30,001 | 7.4 scan | 30.2 scan | 0.05 seek |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.31 scan | 1.3 scan | 1.3 scan |
| 9,501 | 3.4 scan | 12.2 scan | 12.2 scan |
| 25,001 | 9.5 scan | 32.6 scan | 32.6 scan |
| 39,501 | 15.4 scan | 51.6 scan | 51.6 scan |
| 40,501 | 15.8 scan | 0.03 seek | 0.03 seek |
| 50,000 | 20.1 scan | 0.03 seek | 0.03 seek |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.21 scan | 0.80 scan | 0.80 scan |
| 9,501 | 2.1 scan | 7.5 scan | 7.5 scan |
| 25,001 | 6.5 scan | 21.5 scan | 0.05 seek |
| 39,501 | 11.2 scan | 36.7 scan | 0.05 seek |
| 40,501 | 11.5 scan | 38.2 scan | 0.05 seek |
| 50,000 | 14.4 scan | 0.04 sort | 0.05 seek |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.22 scan | 1.2 scan | 1.2 scan |
| 9,501 | 2.6 scan | 11.6 scan | 11.4 scan |
| 25,001 | 7.2 scan | 30.8 scan | 30.6 scan |
| 39,501 | 11.8 scan | 48.6 scan | 48.6 scan |
| 40,501 | 12.1 scan | 0.03 seek | 0.03 seek |
| 50,000 | 14.4 scan | 0.03 seek | 0.03 seek |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.55 scan | 0.98 scan | 0.99 scan |
| 9,501 | 5.2 scan | 9.4 scan | 9.4 scan |
| 25,001 | 13.8 scan | 26.2 scan | 0.05 seek |
| 39,501 | 22.2 scan | 43.8 scan | 0.05 seek |
| 40,501 | 22.9 scan | 45.0 scan | 0.05 seek |
| 50,000 | 28.1 scan | 56.4 scan | 0.05 seek |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.20 scan | 0.80 scan | 0.80 scan |
| 15,001 | 3.5 scan | 12.7 scan | 0.05 seek |
| 35,001 | 9.1 scan | 34.9 scan | 0.05 seek |
