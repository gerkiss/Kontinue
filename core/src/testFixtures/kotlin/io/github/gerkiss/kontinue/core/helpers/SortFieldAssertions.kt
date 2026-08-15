package io.github.gerkiss.kontinue.core.helpers

import io.github.gerkiss.kontinue.core.SortField
import io.github.gerkiss.kontinue.core.SortFieldReference
import io.github.gerkiss.kontinue.core.SortFieldValueMapper
import kotlin.test.assertEquals

fun <T : Comparable<T>> SortField<T>.assertName(name: String) =
    assertEquals(name, this.name)

fun <T : Comparable<T>> SortField<T>.assertTable(table: String) =
    assertEquals(table, this.table)

fun <T : Comparable<T>> SortField<T>.assertQualifiedName(name: String) =
    assertEquals(name, this.qualifiedName)

fun <T : Comparable<T>> SortField<T>.assertReference(reference: SortFieldReference<T>) =
    assertEquals(reference, this.reference)

fun <T : Comparable<T>> SortField<T>.assertValueMapper(valueMapper: SortFieldValueMapper<T>) =
    assertEquals(valueMapper, this.valueMapper)