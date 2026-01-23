package me.gkiss01.pagination.demo.books.data.table

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.datetime.date

object Books : LongIdTable("books") {
    val title = varchar("title", 255)
    val isbn = varchar("isbn", 20)
    val publishedDate = date("published_date")
    val price = double("price").nullable()
    val pageCount = integer("page_count")
    val authorId = reference("author_id", Authors, onDelete = ReferenceOption.CASCADE, onUpdate = ReferenceOption.CASCADE)
}