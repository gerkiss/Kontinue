package me.gkiss01.pagination.exposed.helpers

import me.gkiss01.pagination.exposed.SortFieldRegistry
import me.gkiss01.pagination.exposed.SortableTable
import me.gkiss01.pagination.exposed.sortField
import org.jetbrains.exposed.v1.core.Table

object Books : Table("books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val score = double("score").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = SortFieldRegistry(
        sortField(id),
        sortField(title),
        sortField(score)
    )
}

object Authors : Table("authors"), SortableTable {
    val id = integer("id")
    val name = varchar("name", 255)
    val bookId = integer("book_id") references Books.id

    override val primaryKey = PrimaryKey(id)

    override val registry = SortFieldRegistry(
        sortField(id),
        sortField(name)
    )
}