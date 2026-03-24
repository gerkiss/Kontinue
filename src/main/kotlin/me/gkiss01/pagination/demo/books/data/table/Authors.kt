package me.gkiss01.pagination.demo.books.data.table

import me.gkiss01.pagination.exposed.SortFieldRegistry
import me.gkiss01.pagination.exposed.SortableTable
import me.gkiss01.pagination.exposed.sortField
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.datetime.date

object Authors : LongIdTable("authors"), SortableTable {
    val name = varchar("aname", 255)
    val country = varchar("country", 100)
    val birthDate = date("birth_date")
    val rating = double("rating").default(0.0)

    override val registry = SortFieldRegistry(
        sortField(id),
        sortField(name),
        sortField(country),
        sortField(birthDate),
        sortField(rating)
    )
}