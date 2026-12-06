package com.nuist.expense.server

import com.nuist.expense.common.dto.CreateExpenseRequest
import com.nuist.expense.common.dto.UpdateExpenseRequest
import com.nuist.expense.common.model.Category
import com.nuist.expense.server.service.ExpenseService
import com.nuist.expense.server.service.RequestValidationException
import com.nuist.expense.server.service.ResourceNotFoundException
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class ExpenseServiceTest {

    private val fixedClock = Clock.fixed(Instant.parse("2026-12-06T10:00:00Z"), ZoneOffset.UTC)
    private lateinit var repository: FakeExpenseRepository
    private lateinit var service: ExpenseService

    @BeforeEach
    fun setUp() {
        repository = FakeExpenseRepository()
        service = ExpenseService(repository, fixedClock)
    }

    @Test
    fun `create assigns id and defaults date to today`() {
        val record = service.create(request())

        assertEquals(1L, record.id)
        assertEquals("2026-12-06", record.date.toString())
        assertEquals(Category.FOOD, record.category)
        assertEquals("12.50", record.amount.toPlainString())
    }

    @Test
    fun `create rejects non-numeric amount`() {
        val error = assertThrows(RequestValidationException::class.java) {
            service.create(request(amount = "abc"))
        }
        assertEquals("amount", error.field)
    }

    @Test
    fun `create rejects zero and negative amounts`() {
        assertThrows(RequestValidationException::class.java) { service.create(request(amount = "0")) }
        assertThrows(RequestValidationException::class.java) { service.create(request(amount = "-5")) }
    }

    @Test
    fun `create rejects amount with more than two decimals`() {
        assertThrows(RequestValidationException::class.java) { service.create(request(amount = "12.345")) }
    }

    @Test
    fun `create rejects blank description and unknown category`() {
        assertThrows(RequestValidationException::class.java) { service.create(request(description = "  ")) }
        assertThrows(RequestValidationException::class.java) { service.create(request(category = "Rockets")) }
    }

    @Test
    fun `update changes only supplied fields`() {
        val created = service.create(request())
        val updated = service.update(created.id, UpdateExpenseRequest(amount = "20.00"))

        assertEquals("20.00", updated.amount.toPlainString())
        assertEquals("Lunch", updated.description)
        assertEquals(Category.FOOD, updated.category)
    }

    @Test
    fun `update missing id throws not found`() {
        assertThrows(ResourceNotFoundException::class.java) {
            service.update(99L, UpdateExpenseRequest(amount = "1.00"))
        }
    }

    @Test
    fun `delete removes record and second delete reports not found`() {
        val created = service.create(request())
        service.delete(created.id)
        assertThrows(ResourceNotFoundException::class.java) { service.delete(created.id) }
    }

    @Test
    fun `list filters by category and month`() {
        service.create(request(amount = "10.00", category = "Food", date = "2026-12-01"))
        service.create(request(amount = "20.00", category = "Transport", date = "2026-11-20"))

        val food = service.list("Food", null)
        assertEquals(1, food.size)
        assertEquals(Category.FOOD, food.single().category)

        val december = service.list(null, "2026-12")
        assertEquals(1, december.size)
    }

    @Test
    fun `list rejects malformed month`() {
        assertThrows(RequestValidationException::class.java) { service.list(null, "12-2026") }
    }

    @Test
    fun `report aggregates totals and flags over budget`() {
        service.create(request(amount = "100.00", category = "Food"))
        service.create(request(amount = "50.00", category = "Food"))
        service.create(request(amount = "30.00", category = "Transport"))

        val report = service.report(null)
        assertEquals(3, report.expenseCount)
        assertEquals("180.00", report.grandTotal.toPlainString())

        val food = report.totals.single { it.category == Category.FOOD }
        assertEquals(2, food.count)
        assertFalse(food.overBudget)
    }

    @Test
    fun `report marks category over budget when total exceeds limit`() {
        service.create(request(amount = "1500.00", category = "Food"))
        service.create(request(amount = "1.00", category = "Food"))

        val food = service.report(null).totals.single { it.category == Category.FOOD }
        assertTrue(food.overBudget)
    }

    private fun request(
        description: String = "Lunch",
        amount: String = "12.50",
        category: String = "Food",
        date: String? = null,
        note: String? = null,
    ) = CreateExpenseRequest(description, amount, category, date, note)
}
