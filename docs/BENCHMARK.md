# Benchmark

Every scenario of the [benchmark module](../benchmark) at every page it measures. The time to fetch one
page from a table of 1,000,000 rows, 20 rows per page, in milliseconds (the median of 15 calls after 5
warm-up calls): with `OFFSET`, and with Kontinue in Normal and Fast mode. Each database ran in its
default configuration on an Apple M1 with 16 GB of RAM, with an index that matches the sort. Every
scenario runs on freshly loaded tables, which PostgreSQL vacuums before the timing starts.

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
| 1,001 | 1.1 | 2.0 | 0.55 |
| 10,001 | 6.3 | 13.5 | 0.35 |
| 50,000 | 30.0 | 65.1 | 0.28 |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 4.2 | 1.9 | 0.40 |
| 10,001 | 37.0 | 13.2 | 0.25 |
| 50,000 | 178.7 | 60.7 | 0.18 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.4 | 2.4 | 0.14 |
| 10,001 | 12.7 | 21.9 | 0.13 |
| 50,000 | 46.2 | 85.9 | 0.09 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.68 | 1.8 | 2.3 |
| 10,001 | 8.1 | 18.2 | 22.5 |
| 30,001 | 24.5 | 48.9 | 29.7 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.64 | 2.5 | 2.4 |
| 10,001 | 24.1 | 39.9 | 44.0 |
| 30,001 | 49.0 | 83.1 | 31.3 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.76 | 2.2 | 2.0 |
| 9,501 | 7.5 | 18.0 | 18.0 |
| 25,001 | 19.2 | 46.6 | 44.0 |
| 39,501 | 24.7 | 68.5 | 68.4 |
| 40,501 | 25.4 | 0.09 | 0.07 |
| 50,000 | 31.8 | 0.06 | 0.06 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.64 | 1.4 | 1.5 |
| 9,501 | 7.6 | 27.1 | 27.2 |
| 25,001 | 20.2 | 52.0 | 0.07 |
| 39,501 | 31.6 | 74.2 | 0.07 |
| 40,501 | 32.3 | 75.7 | 0.07 |
| 50,000 | 43.2 | 94.8 | 0.06 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.67 | 2.2 | 2.4 |
| 9,501 | 11.0 | 23.0 | 23.1 |
| 25,001 | 23.3 | 53.6 | 53.8 |
| 39,501 | 35.1 | 80.7 | 81.7 |
| 40,501 | 36.6 | 0.05 | 0.06 |
| 50,000 | 45.1 | 0.06 | 0.05 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.64 | 1.3 | 1.3 |
| 9,501 | 8.1 | 18.3 | 18.3 |
| 25,001 | 27.3 | 52.0 | 0.06 |
| 39,501 | 42.9 | 79.9 | 0.06 |
| 40,501 | 39.6 | 76.6 | 0.06 |
| 50,000 | 47.1 | 91.9 | 0.05 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.69 | 1.3 | 1.2 |
| 15,001 | 12.7 | 32.0 | 13.5 |
| 35,001 | 29.8 | 69.8 | 13.2 |

## PostgreSQL 17.12

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.1 | 1.7 | 0.26 |
| 10,001 | 7.9 | 14.2 | 0.25 |
| 50,000 | 41.1 | 72.5 | 0.20 |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 10.6 | 1.6 | 0.28 |
| 10,001 | 76.4 | 14.2 | 0.27 |
| 50,000 | 347.8 | 72.6 | 0.27 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.91 | 1.5 | 0.18 |
| 10,001 | 7.9 | 14.1 | 0.16 |
| 50,000 | 40.9 | 72.2 | 0.19 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.87 | 1.8 | 0.18 |
| 10,001 | 8.1 | 16.2 | 0.14 |
| 30,001 | 23.1 | 46.0 | 0.18 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.93 | 1.9 | 0.18 |
| 10,001 | 7.6 | 16.4 | 0.15 |
| 30,001 | 23.7 | 46.8 | 0.16 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.87 | 1.6 | 1.7 |
| 9,501 | 7.3 | 14.3 | 14.3 |
| 25,001 | 19.8 | 38.2 | 38.1 |
| 39,501 | 31.2 | 60.1 | 60.1 |
| 40,501 | 32.2 | 0.12 | 0.14 |
| 50,000 | 38.7 | 0.15 | 0.13 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.86 | 1.2 | 1.2 |
| 9,501 | 6.6 | 9.7 | 9.7 |
| 25,001 | 19.0 | 32.1 | 0.19 |
| 39,501 | 30.4 | 52.6 | 0.15 |
| 40,501 | 31.2 | 54.0 | 0.16 |
| 50,000 | 38.7 | 67.4 | 0.14 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.93 | 1.6 | 1.6 |
| 9,501 | 7.3 | 14.3 | 14.3 |
| 25,001 | 19.7 | 38.2 | 38.2 |
| 39,501 | 31.3 | 60.3 | 60.3 |
| 40,501 | 32.1 | 0.15 | 0.13 |
| 50,000 | 38.7 | 0.13 | 0.16 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.81 | 1.2 | 1.1 |
| 9,501 | 6.6 | 9.7 | 9.7 |
| 25,001 | 18.8 | 32.1 | 0.18 |
| 39,501 | 30.4 | 52.8 | 0.15 |
| 40,501 | 31.1 | 53.9 | 0.16 |
| 50,000 | 38.5 | 67.5 | 0.14 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.79 | 1.1 | 1.1 |
| 15,001 | 10.7 | 19.1 | 0.14 |
| 35,001 | 26.4 | 49.1 | 0.19 |

## MySQL 8.4.9

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.4 | 0.59 | 0.59 |
| 10,001 | 18.1 | 0.52 | 0.46 |
| 50,000 | 87.8 | 0.38 | 0.44 |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 15.0 | 0.48 | 0.50 |
| 10,001 | 145.2 | 0.44 | 0.46 |
| 50,000 | 735.5 | 0.36 | 0.39 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.9 | 0.42 | 0.41 |
| 10,001 | 27.1 | 0.41 | 0.46 |
| 50,000 | 135.5 | 0.26 | 0.26 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 3.3 | 3.9 |
| 10,001 | 16.5 | 0.33 | 0.31 |
| 30,001 | 49.3 | 0.31 | 0.34 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 3.3 | 4.7 | 5.3 |
| 10,001 | 30.8 | 0.33 | 0.34 |
| 30,001 | 92.3 | 0.38 | 0.35 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 234.5 | 198.8 | 198.8 |
| 9,501 | 284.4 | 197.9 | 197.8 |
| 25,001 | 306.9 | 195.0 | 195.6 |
| 39,501 | 323.2 | 34.6 | 34.5 |
| 40,501 | 323.6 | 30.6 | 30.6 |
| 50,000 | 331.2 | 0.24 | 0.26 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 0.31 | 0.31 |
| 9,501 | 15.1 | 0.28 | 0.27 |
| 25,001 | 42.8 | 0.29 | 0.29 |
| 39,501 | 68.9 | 0.32 | 0.33 |
| 40,501 | 70.7 | 0.29 | 0.33 |
| 50,000 | 87.6 | 0.27 | 0.27 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.0 | 0.33 | 0.33 |
| 9,501 | 17.2 | 0.29 | 0.31 |
| 25,001 | 45.0 | 0.33 | 0.30 |
| 39,501 | 71.0 | 0.33 | 0.31 |
| 40,501 | 72.7 | 28.1 | 28.1 |
| 50,000 | 87.6 | 0.22 | 0.22 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 243.5 | 173.7 | 173.7 |
| 9,501 | 284.5 | 152.6 | 152.6 |
| 25,001 | 309.3 | 117.7 | 146.4 |
| 39,501 | 328.9 | 49.7 | 61.9 |
| 40,501 | 330.2 | 45.1 | 56.3 |
| 50,000 | 342.1 | 0.25 | 0.28 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.7 | 0.23 | 0.27 |
| 15,001 | 24.3 | 0.27 | 0.31 |
| 35,001 | 58.7 | 0.31 | 0.32 |

## SQLite 3.50.3

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.22 | 0.98 | 0.07 |
| 10,001 | 2.3 | 10.2 | 0.07 |
| 50,000 | 11.8 | 0.05 | 0.05 |

### Ascending by a title, LEFT joined to a table missing every fifth row

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 3.2 | 1.0 | 0.10 |
| 10,001 | 33.9 | 9.9 | 0.08 |
| 50,000 | 171.6 | 0.08 | 0.07 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.16 | 0.94 | 0.05 |
| 10,001 | 2.1 | 9.6 | 0.05 |
| 50,000 | 12.0 | 0.04 | 0.05 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.16 | 1.1 | 0.05 |
| 10,001 | 1.8 | 10.9 | 0.05 |
| 30,001 | 5.5 | 29.3 | 0.05 |

### Descending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.16 | 1.1 | 0.05 |
| 10,001 | 1.8 | 10.8 | 0.05 |
| 30,001 | 5.4 | 29.0 | 0.05 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.22 | 1.2 | 1.2 |
| 9,501 | 2.6 | 11.9 | 12.0 |
| 25,001 | 7.2 | 31.8 | 31.7 |
| 39,501 | 12.0 | 50.8 | 50.9 |
| 40,501 | 12.4 | 0.03 | 0.03 |
| 50,000 | 16.1 | 0.03 | 0.03 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.16 | 0.72 | 0.73 |
| 9,501 | 1.7 | 6.9 | 6.9 |
| 25,001 | 5.2 | 20.5 | 0.05 |
| 39,501 | 9.1 | 35.1 | 0.05 |
| 40,501 | 9.3 | 36.2 | 0.05 |
| 50,000 | 11.7 | 0.04 | 0.05 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.16 | 1.2 | 1.2 |
| 9,501 | 2.1 | 11.2 | 11.2 |
| 25,001 | 5.9 | 30.3 | 30.0 |
| 39,501 | 9.8 | 47.6 | 47.6 |
| 40,501 | 10.0 | 0.03 | 0.03 |
| 50,000 | 11.9 | 0.03 | 0.02 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.41 | 0.97 | 1.00 |
| 9,501 | 4.1 | 9.4 | 9.5 |
| 25,001 | 11.0 | 25.7 | 0.04 |
| 39,501 | 18.0 | 42.2 | 0.04 |
| 40,501 | 18.6 | 43.8 | 0.04 |
| 50,000 | 23.0 | 55.2 | 0.04 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.15 | 0.75 | 0.72 |
| 15,001 | 2.8 | 12.1 | 0.05 |
| 35,001 | 7.2 | 33.8 | 0.05 |
