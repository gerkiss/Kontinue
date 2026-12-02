# Benchmark

Every scenario of the [benchmark module](../benchmark) at every page it measures. The time to fetch one
page from a table of 1,000,000 rows, 20 rows per page, in milliseconds (the median of 15 calls after 5
warm-up calls): with `OFFSET`, and with Kontinue in Normal and Fast mode. Each database ran in its
default configuration on an Apple M1 with 16 GB of RAM, with an index that matches the sort.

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
| 1,001 | 1.00 | 4.7 | 0.59 |
| 10,001 | 6.1 | 11.0 | 0.50 |
| 50,000 | 31.5 | 55.7 | 0.32 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.97 | 4.6 | 0.44 |
| 10,001 | 15.6 | 30.2 | 0.24 |
| 50,000 | 46.2 | 89.7 | 0.50 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.75 | 1.7 | 2.1 |
| 10,001 | 7.8 | 17.2 | 16.5 |
| 30,001 | 22.8 | 36.9 | 21.0 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.56 | 1.7 | 1.7 |
| 10,001 | 16.1 | 33.6 | 36.2 |
| 30,001 | 31.1 | 56.8 | 21.4 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.57 | 1.7 | 1.6 |
| 9,501 | 6.7 | 15.6 | 15.7 |
| 25,001 | 17.3 | 36.9 | 36.9 |
| 39,501 | 21.0 | 58.0 | 58.0 |
| 40,501 | 21.7 | 0.13 | 0.11 |
| 50,000 | 26.8 | 0.08 | 0.08 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.58 | 1.2 | 1.1 |
| 9,501 | 7.9 | 26.4 | 26.4 |
| 25,001 | 19.1 | 49.0 | 0.10 |
| 39,501 | 32.9 | 71.5 | 0.08 |
| 40,501 | 32.3 | 69.1 | 0.07 |
| 50,000 | 42.2 | 95.7 | 0.06 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.55 | 1.6 | 1.6 |
| 9,501 | 6.8 | 15.8 | 15.8 |
| 25,001 | 17.2 | 39.2 | 38.9 |
| 39,501 | 24.6 | 60.7 | 61.1 |
| 40,501 | 25.2 | 0.06 | 0.05 |
| 50,000 | 30.7 | 0.05 | 0.05 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.77 | 1.4 | 1.3 |
| 9,501 | 6.6 | 17.7 | 17.7 |
| 25,001 | 18.2 | 40.4 | 0.06 |
| 39,501 | 28.2 | 59.7 | 0.06 |
| 40,501 | 28.8 | 61.0 | 0.06 |
| 50,000 | 35.4 | 73.7 | 0.05 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.55 | 1.3 | 1.1 |
| 15,001 | 11.0 | 32.3 | 10.6 |
| 35,001 | 26.7 | 66.2 | 10.6 |

## PostgreSQL 17.12

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 2.5 | 0.27 |
| 10,001 | 14.3 | 21.0 | 0.27 |
| 50,000 | 70.2 | 101.8 | 0.21 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.2 | 0.21 |
| 10,001 | 14.5 | 20.9 | 0.18 |
| 50,000 | 71.8 | 103.0 | 0.22 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.5 | 0.20 |
| 10,001 | 14.1 | 22.6 | 0.20 |
| 30,001 | 41.7 | 64.7 | 0.19 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.4 | 0.15 |
| 10,001 | 14.1 | 23.0 | 0.19 |
| 30,001 | 42.6 | 65.8 | 0.16 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.6 | 2.8 | 2.8 |
| 9,501 | 13.5 | 21.1 | 21.4 |
| 25,001 | 35.8 | 55.7 | 54.5 |
| 39,501 | 56.8 | 84.6 | 90.9 |
| 40,501 | 63.8 | 0.19 | 0.16 |
| 50,000 | 76.4 | 0.15 | 0.14 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 1.9 | 1.8 |
| 9,501 | 17.6 | 20.2 | 20.5 |
| 25,001 | 39.4 | 52.5 | 0.18 |
| 39,501 | 63.0 | 83.0 | 0.15 |
| 40,501 | 62.8 | 87.5 | 0.20 |
| 50,000 | 81.5 | 106.5 | 0.21 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.3 | 2.3 |
| 9,501 | 13.7 | 21.2 | 20.8 |
| 25,001 | 39.4 | 54.8 | 55.9 |
| 39,501 | 56.0 | 85.3 | 85.7 |
| 40,501 | 58.0 | 0.15 | 0.18 |
| 50,000 | 38.8 | 0.14 | 0.14 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.6 | 1.8 | 1.9 |
| 9,501 | 16.6 | 19.5 | 19.3 |
| 25,001 | 38.7 | 52.3 | 0.16 |
| 39,501 | 59.7 | 81.9 | 0.14 |
| 40,501 | 60.3 | 84.0 | 0.18 |
| 50,000 | 73.9 | 102.4 | 0.15 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 1.8 | 1.8 |
| 15,001 | 23.6 | 31.8 | 0.13 |
| 35,001 | 55.5 | 78.8 | 0.18 |

## MySQL 8.4.9

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.4 | 0.65 | 0.62 |
| 10,001 | 18.1 | 0.54 | 0.55 |
| 50,000 | 88.5 | 0.41 | 0.41 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 3.0 | 0.52 | 0.56 |
| 10,001 | 27.8 | 0.49 | 0.51 |
| 50,000 | 136.5 | 0.31 | 0.31 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.9 | 3.3 | 4.0 |
| 10,001 | 16.6 | 0.35 | 0.32 |
| 30,001 | 49.3 | 0.31 | 0.28 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 3.7 | 5.4 | 6.1 |
| 10,001 | 32.9 | 0.40 | 0.36 |
| 30,001 | 92.7 | 0.42 | 0.43 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 239.8 | 198.7 | 198.9 |
| 9,501 | 287.4 | 197.5 | 197.6 |
| 25,001 | 312.3 | 194.9 | 194.9 |
| 39,501 | 326.1 | 34.4 | 34.4 |
| 40,501 | 328.7 | 30.6 | 30.6 |
| 50,000 | 336.3 | 0.21 | 0.25 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 0.30 | 0.29 |
| 9,501 | 15.1 | 0.28 | 0.30 |
| 25,001 | 42.8 | 0.33 | 0.29 |
| 39,501 | 68.8 | 0.30 | 0.28 |
| 40,501 | 70.5 | 0.28 | 0.28 |
| 50,000 | 87.5 | 0.25 | 0.28 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.1 | 0.29 | 0.29 |
| 9,501 | 17.1 | 0.28 | 0.33 |
| 25,001 | 45.0 | 0.27 | 0.31 |
| 39,501 | 71.0 | 0.32 | 0.32 |
| 40,501 | 72.7 | 28.1 | 28.1 |
| 50,000 | 87.5 | 0.22 | 0.22 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 245.9 | 173.6 | 173.8 |
| 9,501 | 287.2 | 152.5 | 152.6 |
| 25,001 | 312.8 | 122.1 | 156.6 |
| 39,501 | 340.3 | 54.1 | 63.9 |
| 40,501 | 337.1 | 45.1 | 56.4 |
| 50,000 | 348.5 | 0.26 | 0.26 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 0.30 | 0.30 |
| 15,001 | 24.4 | 0.36 | 0.35 |
| 35,001 | 59.5 | 0.32 | 0.33 |

## SQLite 3.50.3

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.23 | 0.98 | 0.07 |
| 10,001 | 2.4 | 10.2 | 0.07 |
| 50,000 | 12.2 | 0.05 | 0.06 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.18 | 0.95 | 0.06 |
| 10,001 | 2.1 | 9.6 | 0.05 |
| 50,000 | 12.0 | 0.05 | 0.05 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.17 | 1.1 | 0.05 |
| 10,001 | 1.8 | 10.9 | 0.05 |
| 30,001 | 5.5 | 29.3 | 0.05 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.17 | 1.2 | 0.06 |
| 10,001 | 2.0 | 11.6 | 0.06 |
| 30,001 | 6.0 | 30.0 | 0.06 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.24 | 1.3 | 1.3 |
| 9,501 | 3.1 | 12.5 | 12.0 |
| 25,001 | 7.2 | 31.8 | 32.0 |
| 39,501 | 12.0 | 53.5 | 50.8 |
| 40,501 | 12.3 | 0.04 | 0.04 |
| 50,000 | 16.0 | 0.04 | 0.04 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.17 | 0.73 | 0.73 |
| 9,501 | 1.7 | 6.9 | 7.1 |
| 25,001 | 5.2 | 20.5 | 0.05 |
| 39,501 | 9.0 | 35.1 | 0.05 |
| 40,501 | 9.2 | 36.6 | 0.05 |
| 50,000 | 11.6 | 0.04 | 0.05 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.16 | 1.2 | 1.2 |
| 9,501 | 2.1 | 11.2 | 11.2 |
| 25,001 | 5.7 | 29.9 | 29.9 |
| 39,501 | 10.2 | 55.1 | 47.6 |
| 40,501 | 9.7 | 0.03 | 0.03 |
| 50,000 | 11.6 | 0.03 | 0.03 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.41 | 0.99 | 0.98 |
| 9,501 | 4.1 | 9.4 | 9.4 |
| 25,001 | 12.3 | 26.5 | 0.05 |
| 39,501 | 19.1 | 42.0 | 0.05 |
| 40,501 | 18.4 | 43.2 | 0.05 |
| 50,000 | 22.8 | 54.3 | 0.05 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.16 | 0.75 | 0.73 |
| 15,001 | 2.9 | 12.8 | 0.06 |
| 35,001 | 7.1 | 34.0 | 0.05 |
