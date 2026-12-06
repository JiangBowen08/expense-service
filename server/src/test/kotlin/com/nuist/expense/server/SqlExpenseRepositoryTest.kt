package com.nuist.expense.server

import com.nuist.expense.common.model.Category
import com.nuist.expense.server.db.ExpensesTable
import com.nuist.expense.server.db.SqlExpenseRepository
import com.nuist.expense.server.service.ExpenseRecord
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.deleteAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

class SqlExpenseRepositoryTest {

    private lateinit var repository: SqlExpenseRepository

    @BeforeEach
    fun setUp() {
        Database.connect("jdbc:h2:mem:repo_test;DB_CLOSE_DELAY=-1", "org.h2.Driver")
        transaction {
            SchemaUtils.create(ExpensesTable)
            ExpensesTable.deleteAll()
        }
        repository = SqlExpenseRepository()
    }

    @Test
    fun `insert then find by id round trips all fields`() {
        val saved = repository.insert(sampleRecord())

        val loaded = repository.findById(saved.id)
        assertEquals(saved, loaded)
        assertEquals(Category.FOOD, loaded!!.category)
        assertEquals("12.50", loaded.amount.toPlainString())
    }

    @Test
    fun `find all returns every stored record`() {
        repository.insert(sampleRecord(description = "First"))
        repository.insert(sampleRecord(description = "Second"))

        assertEquals(2, repository.findAll().size)
    }

    @Test
    fun `update persists changed fields`() {
        val saved = repository.insert(sampleRecord())
        val changed = saved.copy(amount = BigDecimal("40.00"), category = Category.TRANSPORT)

        val updated = repository.update(changed)
        assertEquals(BigDecimal("40.00"), updated.amount)
        assertEquals(Category.TRANSPORT, repository.findById(saved.id)?.category)
    }

    @Test
    fun `delete removes the record`() {
        val saved = repository.insert(sampleRecord())
        assertTrue(repository.delete(saved.id))
        assertNull(repository.findById(saved.id))
    }

    @Test
    fun `delete missing id returns false`() {
        assertTrue(!repository.delete(123L))
    }

    private fun sampleRecord(
        description: String = "Lunch",
        amount: BigDecimal = BigDecimal("12.50"),
        category: Category = Category.FOOD,
        date: LocalDate = LocalDate.of(2026, 12, 1),
    ) = ExpenseRecord(
        id = 0,
        description = description,
        amount = amount,
        category = category,
        date = date,
        note = "",
        createdAt = Instant.parse("2026-12-01T09:00:00Z"),
    )
}
