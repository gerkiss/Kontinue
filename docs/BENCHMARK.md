# Benchmark

Every scenario of the [benchmark module](../benchmark) at every page it measures. The time to fetch one
page from a table of 1,000,000 rows, 20 rows per page, in milliseconds (the median of 15 calls after 5
warm-up calls): with `OFFSET`, and with Kontinue in Normal and Fast mode. Each database ran in its
default configuration on an Apple M1 with 16 GB of RAM, with an index that matches the sort.

In the nullable scenarios a fifth of the titles is null. With the nulls first, pages 1,001 and 9,501 are
among the nulls; with the nulls last, pages 40,501 and 50,000 are.

To run it on your own databases:

```bash
./gradlew :benchmark:run
```

## H2 2.5.252

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.1 | 2.3 | 0.66 |
| 10,001 | 7.4 | 14.7 | 1.00 |
| 50,000 | 37.7 | 68.1 | 0.32 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.80 | 4.6 | 0.62 |
| 10,001 | 19.0 | 33.7 | 0.29 |
| 50,000 | 57.8 | 85.9 | 0.19 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.71 | 1.4 | 1.7 |
| 10,001 | 7.8 | 13.2 | 15.2 |
| 30,001 | 22.0 | 36.4 | 20.8 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.59 | 1.9 | 1.7 |
| 9,501 | 5.8 | 15.2 | 15.2 |
| 25,001 | 14.5 | 40.6 | 39.0 |
| 39,501 | 25.1 | 63.3 | 62.3 |
| 40,501 | 25.2 | 0.14 | 0.11 |
| 50,000 | 30.6 | 0.10 | 0.08 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.58 | 1.2 | 1.1 |
| 9,501 | 6.8 | 24.6 | 24.6 |
| 25,001 | 17.5 | 45.8 | 0.08 |
| 39,501 | 27.6 | 64.4 | 0.08 |
| 40,501 | 28.3 | 65.7 | 0.08 |
| 50,000 | 36.1 | 80.8 | 0.07 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.56 | 1.8 | 1.8 |
| 9,501 | 14.5 | 34.3 | 34.3 |
| 25,001 | 27.0 | 63.1 | 63.1 |
| 39,501 | 37.1 | 86.0 | 86.0 |
| 40,501 | 37.8 | 0.06 | 0.06 |
| 50,000 | 47.3 | 0.06 | 0.05 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 0.57 | 1.4 | 1.3 |
| 9,501 | 7.2 | 26.7 | 26.7 |
| 25,001 | 24.6 | 61.8 | 0.06 |
| 39,501 | 35.7 | 80.5 | 0.06 |
| 40,501 | 36.3 | 81.6 | 0.06 |
| 50,000 | 42.8 | 93.0 | 0.06 |

## PostgreSQL 17.12

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.7 | 2.4 | 0.26 |
| 10,001 | 14.9 | 21.3 | 0.25 |
| 50,000 | 73.7 | 104.8 | 0.22 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.2 | 0.21 |
| 10,001 | 14.3 | 20.6 | 0.17 |
| 50,000 | 70.5 | 101.9 | 0.18 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.4 | 2.4 |
| 10,001 | 13.9 | 22.6 | 23.1 |
| 30,001 | 41.7 | 64.6 | 30.8 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.3 | 2.3 |
| 9,501 | 13.5 | 20.5 | 20.5 |
| 25,001 | 35.2 | 53.5 | 53.5 |
| 39,501 | 55.5 | 84.4 | 84.5 |
| 40,501 | 57.2 | 0.15 | 0.15 |
| 50,000 | 74.2 | 0.14 | 0.13 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 1.8 | 1.8 |
| 9,501 | 17.4 | 20.0 | 20.1 |
| 25,001 | 39.2 | 52.2 | 0.20 |
| 39,501 | 59.6 | 81.3 | 0.15 |
| 40,501 | 61.1 | 83.6 | 0.16 |
| 50,000 | 74.2 | 103.0 | 0.15 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 2.4 | 2.4 |
| 9,501 | 13.6 | 20.7 | 20.6 |
| 25,001 | 35.4 | 53.9 | 53.9 |
| 39,501 | 55.8 | 84.8 | 85.0 |
| 40,501 | 57.2 | 0.16 | 0.14 |
| 50,000 | 73.9 | 0.14 | 0.14 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.5 | 1.8 | 1.8 |
| 9,501 | 17.5 | 20.1 | 20.2 |
| 25,001 | 39.2 | 52.3 | 0.14 |
| 39,501 | 59.6 | 81.6 | 0.17 |
| 40,501 | 61.0 | 83.6 | 0.18 |
| 50,000 | 73.8 | 102.5 | 0.17 |

## MySQL 8.4.9

### Ascending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.4 | 0.67 | 0.61 |
| 10,001 | 17.8 | 0.51 | 0.54 |
| 50,000 | 87.6 | 0.41 | 0.40 |

### Descending by a title

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.2 | 0.42 | 0.46 |
| 10,001 | 18.4 | 0.37 | 0.37 |
| 50,000 | 87.5 | 0.29 | 0.31 |

### Ascending by a column with three values

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.9 | 3.3 | 3.9 |
| 10,001 | 16.5 | 0.35 | 0.32 |
| 30,001 | 49.2 | 0.30 | 0.34 |

### Ascending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 241.4 | 198.7 | 199.0 |
| 9,501 | 293.3 | 197.8 | 197.7 |
| 25,001 | 317.9 | 195.1 | 195.0 |
| 39,501 | 336.4 | 34.5 | 34.5 |
| 40,501 | 337.2 | 30.6 | 30.6 |
| 50,000 | 343.6 | 0.27 | 0.26 |

### Ascending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 1.8 | 0.27 | 0.32 |
| 9,501 | 15.1 | 0.31 | 0.26 |
| 25,001 | 42.7 | 0.33 | 0.33 |
| 39,501 | 68.7 | 0.33 | 0.33 |
| 40,501 | 70.6 | 0.29 | 0.28 |
| 50,000 | 87.6 | 0.26 | 0.30 |

### Descending by a nullable title, nulls last

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 2.0 | 0.31 | 0.32 |
| 9,501 | 17.2 | 0.32 | 0.28 |
| 25,001 | 44.9 | 0.34 | 0.32 |
| 39,501 | 71.0 | 0.31 | 0.29 |
| 40,501 | 72.7 | 27.3 | 27.4 |
| 50,000 | 87.6 | 0.25 | 0.25 |

### Descending by a nullable title, nulls first

| Page | `OFFSET` | Normal mode | Fast mode |
| ---: | ---: | ---: | ---: |
| 1,001 | 246.4 | 169.6 | 169.7 |
| 9,501 | 291.3 | 149.7 | 149.6 |
| 25,001 | 318.3 | 115.9 | 144.9 |
| 39,501 | 336.9 | 48.9 | 61.3 |
| 40,501 | 339.2 | 44.4 | 55.8 |
| 50,000 | 351.2 | 0.27 | 0.25 |
