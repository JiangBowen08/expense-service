package com.nuist.expense.server.db

import com.nuist.expense.server.service.MAX_DESCRIPTION_LENGTH
import com.nuist.expense.server.service.MAX_NOTE_LENGTH
import org.jetbrains.exposed.sql.Table
import org.jetbrains.exposed.sql.javatime.date

/** Relational schema for a single expense record. */
object ExpensesTable : Table("expenses") {
    val id = long("id").autoIncrement()
    val description = varchar("description", MAX_DESCRIPTION_LENGTH)
    val amount = decimal("amount", 12, 2)
    val category = varchar("category", 30)
    val expenseDate = date("expense_date")
    val note = varchar("note", MAX_NOTE_LENGTH)
    val createdAt = registerColumn("created_at", InstantTimestampColumnType())

    override val primaryKey = PrimaryKey(id)
}
