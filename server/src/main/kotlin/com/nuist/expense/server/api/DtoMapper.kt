package com.nuist.expense.server.api

import com.nuist.expense.common.dto.CategorySummaryDto
import com.nuist.expense.common.dto.ExpenseDto
import com.nuist.expense.common.dto.MonthlyReportDto
import com.nuist.expense.server.service.CategoryAggregate
import com.nuist.expense.server.service.ExpenseRecord
import com.nuist.expense.server.service.ReportResult
import java.math.RoundingMode

/** Maps between domain objects and the wire DTOs defined in the common module. */
object DtoMapper {

    fun toDto(record: ExpenseRecord): ExpenseDto = ExpenseDto(
        id = record.id,
        description = record.description,
        amount = record.amount.setScale(2, RoundingMode.HALF_UP).toPlainString(),
        category = record.category.displayName,
        date = record.date.toString(),
        note = record.note,
        createdAt = record.createdAt.toString(),
    )

    fun toDto(result: ReportResult): MonthlyReportDto = MonthlyReportDto(
        month = result.month,
        categoryTotals = result.totals.map(::toSummaryDto),
        grandTotal = result.grandTotal.setScale(2, RoundingMode.HALF_UP).toPlainString(),
        expenseCount = result.expenseCount,
    )

    private fun toSummaryDto(aggregate: CategoryAggregate): CategorySummaryDto = CategorySummaryDto(
        category = aggregate.category.displayName,
        count = aggregate.count,
        total = aggregate.total.setScale(2, RoundingMode.HALF_UP).toPlainString(),
        budget = aggregate.category.monthlyBudget,
        overBudget = aggregate.overBudget,
    )
}
