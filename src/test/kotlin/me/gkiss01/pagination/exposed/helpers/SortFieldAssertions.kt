package me.gkiss01.pagination.exposed.helpers

import me.gkiss01.pagination.exposed.ColumnValueMapper
import me.gkiss01.pagination.exposed.SortField
import me.gkiss01.pagination.exposed.defaultColumnValueMapper
import me.gkiss01.pagination.exposed.unwrapEntityId
import org.jetbrains.exposed.v1.core.Column
import org.jetbrains.exposed.v1.core.dao.id.EntityID
import kotlin.test.assertEquals

fun <T : Comparable<T>> SortField<T>.assertName(name: String) =
    assertEquals(name, this.name)

fun <T : Comparable<T>> SortField<T>.assertTable(table: String) =
    assertEquals(table, this.table)

fun <T : Comparable<T>> SortField<T>.assertQualifiedName(name: String) =
    assertEquals(name, this.qualifiedName)

@Suppress("UNCHECKED_CAST")
fun <T : Comparable<T>> SortField<T>.assertColumn(column: Column<T>) =
    assertEquals(column as Column<T?>, this.column)

@JvmName("assertColumnNullable")
fun <T : Comparable<T>> SortField<T>.assertColumn(column: Column<T?>) =
    assertEquals(column, this.column)

@Suppress("UNCHECKED_CAST")
@JvmName("assertColumnEntityId")
fun <T : Comparable<T>> SortField<T>.assertColumn(column: Column<EntityID<T>>) {
    val idColumn = column.unwrapEntityId()
    assertEquals(idColumn as Column<T?>, this.column)
}

fun <T : Comparable<T>> SortField<T>.assertMapper(mapper: ColumnValueMapper<T>) =
    assertEquals(mapper, this.mapper)

fun <T : Comparable<T>> SortField<T>.assertMapperIsDefault() =
    assertEquals(defaultColumnValueMapper(), this.mapper)