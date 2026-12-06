package com.nuist.expense.server

import com.nuist.expense.server.service.ExpenseRecord
import com.nuist.expense.server.service.ExpenseRepository

/** In-memory repository used to exercise service and API logic without a database. */
class FakeExpenseRepository : ExpenseRepository {
    val store = LinkedHashMap<Long, ExpenseRecord>()
    private var nextId = 1L

    override fun findAll(): List<ExpenseRecord> = store.values.toList()

    override fun findById(id: Long): ExpenseRecord? = store[id]

    override fun insert(record: ExpenseRecord): ExpenseRecord {
        val saved = record.copy(id = nextId)
        nextId += 1
        store[saved.id] = saved
        return saved
    }

    override fun update(record: ExpenseRecord): ExpenseRecord {
        store[record.id] = record
        return record
    }

    override fun delete(id: Long): Boolean = store.remove(id) != null
}
