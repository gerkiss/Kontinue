package me.gkiss01.pagination.demo.books.data.table

import me.gkiss01.pagination.exposed.SortFieldRegistry
import me.gkiss01.pagination.exposed.SortableTable
import me.gkiss01.pagination.exposed.sortField
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.datetime.date

object Books : LongIdTable("books"), SortableTable {
    val title = varchar("title", 255)
    val isbn = varchar("isbn", 20)
    val publishedDate = date("published_date")
    val price = double("price").nullable()
    val pageCount = integer("page_count")
    val authorId = reference("author_id", Authors, onDelete = ReferenceOption.CASCADE, onUpdate = ReferenceOption.CASCADE)

    override val registry = SortFieldRegistry(
        sortField(id),
        sortField(title),
        sortField(publishedDate),
        sortField(price),
        sortField(pageCount),
        sortField(authorId)
    )
}