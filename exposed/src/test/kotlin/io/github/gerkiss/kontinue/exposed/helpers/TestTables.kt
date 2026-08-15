package io.github.gerkiss.kontinue.exposed.helpers

import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.core.dao.id.IntIdTable

object TestTable : Table("test_table") {
    val id = integer("id")
    val name = varchar("name", 255)
    val score = double("score").nullable()
    val rating = double("rating").nullable()
    val rank = double("rank").nullable()
}

object TestIdTable : IntIdTable("test_id_table")

object AnotherTestTable : Table("another_test_table") {
    val id = integer("id")
    val name = varchar("name", 255)
}