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
| 1,001 | 1.5 | 2.9 | 0.57 |
| 10,001 | 7.7 | 12.3 | 0.43 |
| 50,000 | 41.1 | 74.4 | 0.68 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.73 | 2.1 | 0.35 |
| 10,001 | 9.5 | 17.5 | 0.29 |
| 50,000 | 38.6 | 66.6 | 0.20 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.64 | 1.3 | 1.6 |
| 10,001 | 6.0 | 11.9 | 13.9 |
| 30,001 | 20.3 | 34.3 | 19.7 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.62 | 3.4 | 1.8 |
| 9,501 | 7.1 | 16.1 | 16.1 |
| 25,001 | 18.4 | 41.5 | 41.6 |
| 39,501 | 32.2 | 73.9 | 74.1 |
| 40,501 | 33.3 | 0.13 | 0.11 |
| 50,000 | 41.6 | 0.09 | 0.08 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.58 | 1.2 | 1.2 |
| 9,501 | 6.0 | 25.7 | 25.7 |
| 25,001 | 15.2 | 44.4 | 0.09 |
| 39,501 | 25.3 | 63.0 | 0.09 |
| 40,501 | 25.9 | 64.5 | 0.08 |
| 50,000 | 32.7 | 77.0 | 0.07 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.56 | 1.5 | 1.5 |
| 9,501 | 6.7 | 15.7 | 15.5 |
| 25,001 | 17.5 | 40.0 | 40.0 |
| 39,501 | 27.7 | 63.3 | 63.1 |
| 40,501 | 28.4 | 0.07 | 0.07 |
| 50,000 | 35.4 | 0.06 | 0.05 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.56 | 1.2 | 1.2 |
| 9,501 | 6.2 | 25.8 | 25.8 |
| 25,001 | 17.0 | 46.6 | 0.06 |
| 39,501 | 26.3 | 64.8 | 0.06 |
| 40,501 | 26.9 | 66.2 | 0.06 |
| 50,000 | 32.4 | 76.6 | 0.06 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.58 | 1.3 | 1.1 |
| 15,001 | 12.2 | 32.7 | 11.0 |
| 35,001 | 31.0 | 72.3 | 11.2 |

## PostgreSQL 17.12

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.7 | 2.4 | 0.28 |
| 10,001 | 8.0 | 14.1 | 0.23 |
| 50,000 | 39.2 | 70.4 | 0.22 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.6 | 2.2 | 0.21 |
| 10,001 | 14.3 | 20.7 | 0.20 |
| 50,000 | 70.5 | 101.9 | 0.20 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.5 | 0.20 |
| 10,001 | 13.9 | 22.7 | 0.19 |
| 30,001 | 41.7 | 64.6 | 0.19 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.3 | 2.3 |
| 9,501 | 13.6 | 20.5 | 20.6 |
| 25,001 | 35.2 | 53.6 | 53.6 |
| 39,501 | 55.5 | 84.4 | 84.4 |
| 40,501 | 57.1 | 0.15 | 0.14 |
| 50,000 | 74.7 | 0.15 | 0.14 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.4 | 1.8 | 1.8 |
| 9,501 | 17.9 | 20.4 | 20.6 |
| 25,001 | 39.4 | 52.4 | 0.19 |
| 39,501 | 59.8 | 81.9 | 0.16 |
| 40,501 | 61.3 | 83.8 | 0.15 |
| 50,000 | 74.5 | 103.3 | 0.13 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.3 | 2.3 |
| 9,501 | 13.6 | 20.7 | 20.6 |
| 25,001 | 35.3 | 53.8 | 53.8 |
| 39,501 | 55.7 | 84.8 | 84.8 |
| 40,501 | 57.1 | 0.14 | 0.14 |
| 50,000 | 73.9 | 0.13 | 0.13 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.4 | 1.8 | 1.8 |
| 9,501 | 17.7 | 20.5 | 20.6 |
| 25,001 | 39.5 | 52.6 | 0.14 |
| 39,501 | 60.0 | 81.7 | 0.15 |
| 40,501 | 61.3 | 83.5 | 0.15 |
| 50,000 | 74.0 | 102.8 | 0.14 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.4 | 1.8 | 1.8 |
| 15,001 | 23.3 | 31.4 | 0.15 |
| 35,001 | 55.1 | 77.8 | 0.18 |

## MySQL 8.4.9

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.4 | 0.61 | 0.62 |
| 10,001 | 17.9 | 0.54 | 0.56 |
| 50,000 | 87.7 | 0.43 | 0.40 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.0 | 0.42 | 0.45 |
| 10,001 | 18.2 | 0.38 | 0.38 |
| 50,000 | 87.9 | 0.31 | 0.32 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 3.3 | 3.9 |
| 10,001 | 16.5 | 0.34 | 0.34 |
| 30,001 | 49.2 | 0.33 | 0.33 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 243.5 | 199.2 | 198.9 |
| 9,501 | 297.2 | 197.7 | 198.8 |
| 25,001 | 320.4 | 195.5 | 195.0 |
| 39,501 | 337.1 | 34.5 | 34.5 |
| 40,501 | 338.5 | 30.6 | 30.6 |
| 50,000 | 343.7 | 0.19 | 0.25 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 0.31 | 0.25 |
| 9,501 | 15.1 | 0.31 | 0.29 |
| 25,001 | 42.7 | 0.33 | 0.33 |
| 39,501 | 68.9 | 0.33 | 0.33 |
| 40,501 | 70.6 | 0.30 | 0.31 |
| 50,000 | 87.5 | 0.24 | 0.26 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.1 | 0.33 | 0.31 |
| 9,501 | 17.1 | 0.33 | 0.30 |
| 25,001 | 45.0 | 0.33 | 0.32 |
| 39,501 | 71.1 | 0.33 | 0.29 |
| 40,501 | 72.7 | 27.3 | 27.2 |
| 50,000 | 87.6 | 0.25 | 0.24 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 248.5 | 169.8 | 169.8 |
| 9,501 | 293.7 | 149.5 | 149.6 |
| 25,001 | 319.2 | 115.9 | 144.9 |
| 39,501 | 340.0 | 49.0 | 61.5 |
| 40,501 | 341.3 | 44.3 | 55.7 |
| 50,000 | 352.8 | 0.25 | 0.30 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 0.28 | 0.26 |
| 15,001 | 24.4 | 0.33 | 0.35 |
| 35,001 | 59.1 | 0.32 | 0.35 |

## SQLite 3.50.3

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.23 | 1.0 | 0.08 |
| 10,001 | 2.4 | 10.3 | 0.07 |
| 50,000 | 11.7 | 0.05 | 0.06 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.18 | 0.96 | 0.06 |
| 10,001 | 2.2 | 9.8 | 0.05 |
| 50,000 | 11.6 | 0.05 | 0.05 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.17 | 1.1 | 0.05 |
| 10,001 | 1.8 | 11.1 | 0.05 |
| 30,001 | 5.5 | 29.3 | 0.05 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.22 | 1.3 | 1.3 |
| 9,501 | 2.7 | 12.0 | 12.1 |
| 25,001 | 7.2 | 31.8 | 31.9 |
| 39,501 | 11.9 | 50.6 | 50.8 |
| 40,501 | 12.2 | 0.04 | 0.04 |
| 50,000 | 15.9 | 0.04 | 0.04 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.17 | 0.75 | 0.73 |
| 9,501 | 1.7 | 6.9 | 7.0 |
| 25,001 | 5.2 | 20.4 | 0.05 |
| 39,501 | 8.9 | 35.3 | 0.05 |
| 40,501 | 9.2 | 36.1 | 0.05 |
| 50,000 | 11.6 | 0.05 | 0.05 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.17 | 1.2 | 1.2 |
| 9,501 | 2.1 | 11.3 | 11.2 |
| 25,001 | 5.8 | 30.1 | 30.0 |
| 39,501 | 9.6 | 47.7 | 47.7 |
| 40,501 | 9.9 | 0.03 | 0.03 |
| 50,000 | 12.2 | 0.03 | 0.03 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.41 | 0.99 | 0.99 |
| 9,501 | 4.1 | 9.4 | 9.5 |
| 25,001 | 11.0 | 25.2 | 0.05 |
| 39,501 | 18.2 | 42.0 | 0.05 |
| 40,501 | 18.5 | 43.2 | 0.05 |
| 50,000 | 22.9 | 54.8 | 0.04 |

### Ascending by a nullable column with four values, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.15 | 0.75 | 0.72 |
| 15,001 | 2.8 | 12.1 | 0.05 |
| 35,001 | 7.1 | 33.5 | 0.05 |
