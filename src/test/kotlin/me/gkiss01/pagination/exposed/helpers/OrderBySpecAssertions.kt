package me.gkiss01.pagination.exposed.helpers

import me.gkiss01.pagination.core.SortSpec
import me.gkiss01.pagination.core.helpers.assertSort
import me.gkiss01.pagination.exposed.OrderBySpec
import me.gkiss01.pagination.exposed.ResolvedSortSpec
import me.gkiss01.pagination.exposed.SortField
import org.jetbrains.exposed.v1.core.Expression
import org.jetbrains.exposed.v1.core.SortOrder
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

// region helpers

private fun assertOrderBy(expression: Expression<*>, sortOrder: SortOrder, actual: Pair<Expression<*>, SortOrder>?) {
    assertNotNull(actual, "Expected orderBy entry for expression $expression to be present, but it was not found")
    assertEquals(expression, actual.first, "OrderBy entry for expression $expression expression mismatch")
    assertEquals(sortOrder, actual.second, "OrderBy entry for expression $expression sort order mismatch")
}

private fun assertResolvedSort(sort: SortSpec, field: SortField<*>, actual: ResolvedSortSpec<*>?) {
    assertNotNull(actual, "Expected resolved sort '${sort.field}' to be present, but it was not found")
    assertEquals(sort.direction, actual.direction, "Resolved sort '${sort.field}' direction mismatch")
    assertEquals(sort.pivotValue, actual.sort.pivotValue, "Resolved sort '${sort.field}' pivotValue mismatch")
    assertEquals(field.column, actual.column, "Resolved sort '${sort.field}' column mismatch")
    assertEquals(field.mapper, actual.mapper, "Resolved sort '${sort.field}' mapper mismatch")
}

// endregion

// region normalizedSorts

internal fun OrderBySpec.assertHasNormalized(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, normalizedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun OrderBySpec.assertHasExactlyNormalized(vararg sorts: SortSpec) {
    assertNormalizedCount(sorts.size)
    assertHasNormalized(*sorts)
}

internal fun OrderBySpec.assertNormalizedCount(count: Int) =
    assertEquals(count, normalizedSorts.size, "Expected $count normalized sort(s), got ${normalizedSorts.size}")

internal fun OrderBySpec.assertNormalizedIsEmpty() = assertNormalizedCount(0)

// endregion

// region appliedSorts

internal fun OrderBySpec.assertHasApplied(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, appliedSorts.firstOrNull { s -> s.field == it.field }) }

internal fun OrderBySpec.assertHasExactlyApplied(vararg sorts: SortSpec) {
    assertAppliedCount(sorts.size)
    assertHasApplied(*sorts)
}

internal fun OrderBySpec.assertAppliedCount(count: Int) =
    assertEquals(count, appliedSorts.size, "Expected $count applied sort(s), got ${appliedSorts.size}")

internal fun OrderBySpec.assertAppliedIsEmpty() = assertAppliedCount(0)

// endregion

// region ignoredSorts

internal fun OrderBySpec.assertHasIgnored(vararg sorts: SortSpec) =
    sorts.forEach { assertSort(it, ignoredSorts.firstOrNull { s -> s.field == it.field }) }

internal fun OrderBySpec.assertHasExactlyIgnored(vararg sorts: SortSpec) {
    assertIgnoredCount(sorts.size)
    assertHasIgnored(*sorts)
}

internal fun OrderBySpec.assertIgnoredCount(count: Int) =
    assertEquals(count, ignoredSorts.size, "Expected $count ignored sort(s), got ${ignoredSorts.size}")

internal fun OrderBySpec.assertIgnoredIsEmpty() = assertIgnoredCount(0)

// endregion

// region orderBy

internal fun OrderBySpec.assertHasOrderBy(expression: Expression<*>, sortOrder: SortOrder) =
    assertOrderBy(expression, sortOrder, orderBy.firstOrNull { it.first == expression })

internal fun OrderBySpec.assertHasExactlyOrderBy(vararg entries: Pair<Expression<*>, SortOrder>) {
    assertOrderByCount(entries.size)
    entries.forEach { (expr, order) -> assertHasOrderBy(expr, order) }
}

internal fun OrderBySpec.assertOrderByAt(index: Int, expression: Expression<*>, sortOrder: SortOrder) {
    val entry = orderBy.getOrNull(index)
    assertNotNull(entry, "Expected orderBy entry at index $index, but list has only ${orderBy.size} element(s)")
    assertOrderBy(expression, sortOrder, entry)
}

internal fun OrderBySpec.assertOrderByCount(count: Int) =
    assertEquals(count, orderBy.size, "Expected $count orderBy entry(ies), got ${orderBy.size}")

internal fun OrderBySpec.assertOrderByIsEmpty() = assertOrderByCount(0)

// endregion

// region resolvedSorts

internal fun OrderBySpec.assertHasResolved(sort: SortSpec, field: SortField<*>) =
    assertResolvedSort(sort, field, resolvedSorts.firstOrNull { it.field == sort.field })

internal fun OrderBySpec.assertHasExactlyResolved(vararg entries: Pair<SortSpec, SortField<*>>) {
    assertResolvedCount(entries.size)
    entries.forEach { (sort, field) -> assertHasResolved(sort, field) }
}

internal fun OrderBySpec.assertResolvedCount(count: Int) =
    assertEquals(count, resolvedSorts.size, "Expected $count resolved sort(s), got ${resolvedSorts.size}")

internal fun OrderBySpec.assertResolvedIsEmpty() = assertResolvedCount(0)

// endregion