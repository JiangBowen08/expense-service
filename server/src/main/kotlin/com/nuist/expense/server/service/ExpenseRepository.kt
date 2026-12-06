package com.nuist.expense.server.service

/** Persistence boundary for expenses, implemented by the SQL layer and fakes in tests. */
interface ExpenseRepository {
    fun findAll(): List<ExpenseRecord>
    fun findById(id: Long): ExpenseRecord?
    fun insert(record: ExpenseRecord): ExpenseRecord
    fun update(record: ExpenseRecord): ExpenseRecord
    fun delete(id: Long): Boolean
}
