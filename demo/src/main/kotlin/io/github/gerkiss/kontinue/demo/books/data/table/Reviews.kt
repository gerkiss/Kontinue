package io.github.gerkiss.kontinue.demo.books.data.table

import io.github.gerkiss.kontinue.exposed.SortableTable
import io.github.gerkiss.kontinue.exposed.sortFieldRegistry
import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.dao.id.LongIdTable
import org.jetbrains.exposed.v1.datetime.timestamp

object Reviews : LongIdTable("reviews"), SortableTable {
    val reviewerName = varchar("reviewer_name", 100)
    val rating = integer("rating")
    val comment = text("comment")
    val createdAt = timestamp("created_at")
    val bookId = reference("book_id", Books, onDelete = ReferenceOption.CASCADE, onUpdate = ReferenceOption.CASCADE)

    override val registry = sortFieldRegistry {
        field(reviewerName)
        field(rating)
        field(comment)
        field(createdAt)
        field(bookId)
    }
}
