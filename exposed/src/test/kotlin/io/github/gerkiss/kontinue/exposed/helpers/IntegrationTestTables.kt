package io.github.gerkiss.kontinue.exposed.helpers

import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.Table

object Books : Table("books"), SortableTable {
    val id = integer("id")
    val title = varchar("title", 255)
    val score = double("score").nullable()

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(title)
        field(score)
    }
}

object Authors : Table("authors"), SortableTable {
    val id = integer("id")
    val name = varchar("name", 255)
    val bookId = integer("book_id") references Books.id

    override val primaryKey = PrimaryKey(id)

    override val registry = sortFieldRegistry {
        field(name)
    }
}
