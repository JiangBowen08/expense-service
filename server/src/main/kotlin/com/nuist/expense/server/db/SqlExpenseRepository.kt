package com.nuist.expense.server.db

import com.nuist.expense.common.model.Category
import com.nuist.expense.server.service.ExpenseRecord
import com.nuist.expense.server.service.ExpenseRepository
import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.get
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.update

/** Exposed-backed repository mapping between relational rows and domain records. */
class SqlExpenseRepository : ExpenseRepository {

    override fun findAll(): List<ExpenseRecord> = transaction {
        ExpensesTable.selectAll().orderBy(ExpensesTable.id).map(::toRecord)
    }

    override fun findById(id: Long): ExpenseRecord? = transaction {
        ExpensesTable.selectAll().where { ExpensesTable.id eq id }.singleOrNull()?.let(::toRecord)
    }

    override fun insert(record: ExpenseRecord): ExpenseRecord = transaction {
        val newId = ExpensesTable.insert { row ->
            row[description] = record.description
            row[amount] = record.amount
            row[category] = record.category.name
            row[expenseDate] = record.date
            row[note] = record.note
            row[createdAt] = record.createdAt
        } get ExpensesTable.id
        ExpensesTable.selectAll().where { ExpensesTable.id eq newId }.single().let(::toRecord)
    }

    override fun update(record: ExpenseRecord): ExpenseRecord = transaction {
        ExpensesTable.update({ ExpensesTable.id eq record.id }) { row ->
            row[description] = record.description
            row[amount] = record.amount
            row[category] = record.category.name
            row[expenseDate] = record.date
            row[note] = record.note
        }
        ExpensesTable.selectAll().where { ExpensesTable.id eq record.id }.single().let(::toRecord)
    }

    override fun delete(id: Long): Boolean = transaction {
        ExpensesTable.deleteWhere { builder ->
            with(builder) { ExpensesTable.id eq id }
        } > 0
    }

    private fun toRecord(row: ResultRow): ExpenseRecord = ExpenseRecord(
        id = row[ExpensesTable.id],
        description = row[ExpensesTable.description],
        amount = row[ExpensesTable.amount],
        category = Category.valueOf(row[ExpensesTable.category]),
        date = row[ExpensesTable.expenseDate],
        note = row[ExpensesTable.note],
        createdAt = row[ExpensesTable.createdAt],
    )
}
