# Changelog

## Unreleased

### Breaking Changes

- Developer mistakes no longer throw `PaginationException`

## 0.3.0 - 2026-12-08

### Breaking Changes

- Derive a minimal tie-breaker for join queries

## 0.2.1 - 2026-12-04

### Fixes

- Paging over LEFT, RIGHT and FULL joins

## 0.2.0 - 2026-12-02

### Breaking Changes

- Tie-breaker fields follow the direction of the sort before them

### Changes

- Index support for nullable sort fields through native null ordering
- Fast mode support for nullable sort fields with nulls first
- Index seek to the cursor's row through row value bounds on supported dialects

## 0.1.0 - 2026-11-28

- Initial release.
