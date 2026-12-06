package com.nuist.expense.server.service

import com.nuist.expense.common.dto.CreateExpenseRequest
import com.nuist.expense.common.dto.UpdateExpenseRequest
import com.nuist.expense.common.model.Category
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate

/** Result of the report aggregation for one category. */
data class CategoryAggregate(
    val category: Category,
    val count: Int,
    val total: BigDecimal,
    val overBudget: Boolean,
)

/** The full report as a domain object before DTO mapping. */
data class ReportResult(
    val month: String?,
    val totals: List<CategoryAggregate>,
    val grandTotal: BigDecimal,
    val expenseCount: Int,
)

/**
 * Holds all business rules and keeps the repository focused on storage.
 *
 * A [Clock] is injected so date-based behaviour stays deterministic in tests.
 */
class ExpenseService(
    private val repository: ExpenseRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) {

    fun create(request: CreateExpenseRequest): ExpenseRecord {
        val record = ExpenseRecord(
            id = 0,
            description = validateDescription(request.description),
            amount = parseAmount(request.amount),
            category = resolveCategory(request.category),
            date = parseDate(request.date, LocalDate.now(clock)),
            note = validateNote(request.note),
            createdAt = Instant.now(clock),
        )
        return repository.insert(record)
    }

    fun update(id: Long, request: UpdateExpenseRequest): ExpenseRecord {
        val existing = get(id)
        val updated = existing.copy(
            description = request.description?.let(::validateDescription) ?: existing.description,
            amount = request.amount?.let(::parseAmount) ?: existing.amount,
            category = request.category?.let(::resolveCategory) ?: existing.category,
            date = request.date?.let { parseDate(it, existing.date) } ?: existing.date,
            note = request.note?.let(::validateNote) ?: existing.note,
        )
        return repository.update(updated)
    }

    fun delete(id: Long) {
        if (!repository.delete(id)) throw ResourceNotFoundException("no expense found with id $id")
    }

    fun get(id: Long): ExpenseRecord =
        repository.findById(id) ?: throw ResourceNotFoundException("no expense found with id $id")

    fun list(category: String?, month: String?): List<ExpenseRecord> {
        val resolvedCategory = category?.takeIf { it.isNotBlank() }?.let(::resolveCategory)
        validateMonth(month)
        return repository.findAll()
            .filter { record ->
                (resolvedCategory == null || record.category == resolvedCategory) &&
                    (month == null || monthKey(record.date) == month)
            }
            .sortedWith(compareBy<ExpenseRecord> { it.date }.thenBy { it.id })
    }

    fun report(month: String?): ReportResult {
        validateMonth(month)
        val expenses = repository.findAll()
            .filter { month == null || monthKey(it.date) == month }
        val accumulator = LinkedHashMap<Category, CategoryAggregate>()
        for (expense in expenses) {
            accumulate(accumulator, expense)
        }
        val grandTotal = expenses.fold(BigDecimal.ZERO) { acc, expense -> acc.add(expense.amount) }
        return ReportResult(
            month = month,
            totals = accumulator.values.toList(),
            grandTotal = grandTotal,
            expenseCount = expenses.size,
        )
    }

    private fun accumulate(accumulator: LinkedHashMap<Category, CategoryAggregate>, expense: ExpenseRecord) {
        val current = accumulator[expense.category]
        val total = (current?.total ?: BigDecimal.ZERO).add(expense.amount)
        val count = (current?.count ?: 0) + 1
        val budget = expense.category.monthlyBudget.toBigDecimal()
        accumulator[expense.category] = CategoryAggregate(
            category = expense.category,
            count = count,
            total = total,
            overBudget = total > budget,
        )
    }

    private fun resolveCategory(raw: String?): Category =
        Category.resolve(raw ?: "") ?: throw RequestValidationException(
            "unknown category '$raw'; valid values: ${Category.entries.joinToString { it.displayName }}",
            "category",
        )

    private fun validateMonth(month: String?) {
        if (month.isNullOrBlank()) return
        if (!MONTH_PATTERN.matches(month)) {
            throw RequestValidationException("month must use yyyy-MM format, got '$month'", "month")
        }
    }

    private fun monthKey(date: LocalDate): String = "%04d-%02d".format(date.year, date.monthValue)

    private companion object {
        val MONTH_PATTERN = Regex("""\d{4}-\d{2}""")
    }
}
