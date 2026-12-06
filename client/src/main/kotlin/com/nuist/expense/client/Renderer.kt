package com.nuist.expense.client

import com.nuist.expense.common.dto.ExpenseDto
import com.nuist.expense.common.dto.MonthlyReportDto

/** Renders DTOs as readable, fixed-width text for the terminal. */
object Renderer {

    private const val ID_WIDTH = 5
    private const val DATE_WIDTH = 12
    private const val CATEGORY_WIDTH = 16
    private const val AMOUNT_WIDTH = 12

    fun renderExpenses(expenses: List<ExpenseDto>): String {
        if (expenses.isEmpty()) return "No expenses found."
        val header = buildRow("ID", "DATE", "CATEGORY", "AMOUNT", "DESCRIPTION")
        val divider = "-".repeat(header.length)
        val rows = expenses.joinToString("\n") { expense ->
            buildRow(
                expense.id.toString(),
                expense.date,
                expense.category,
                expense.amount.padStart(AMOUNT_WIDTH - 1),
                expense.description,
            )
        }
        return listOf(header, divider, rows).joinToString("\n")
    }

    fun renderExpense(expense: ExpenseDto, verb: String): String =
        "$verb expense #${expense.id}: ${expense.amount} (${expense.category}) - ${expense.description}"

    fun renderSummary(report: MonthlyReportDto): String {
        val title = report.month?.let { "Summary for $it" } ?: "Summary (all time)"
        if (report.expenseCount == 0) return "$title\nNo expenses found."
        val lines = mutableListOf(title, "")
        for (summary in report.categoryTotals) {
            val flag = if (summary.overBudget) " [OVER BUDGET]" else ""
            lines += "%-16s count=%-3d total=%10s budget=%8d%s".format(
                summary.category,
                summary.count,
                summary.total,
                summary.budget,
                flag,
            )
        }
        lines += ""
        lines += "Expenses: ${report.expenseCount}  Grand total: ${report.grandTotal}"
        return lines.joinToString("\n")
    }

    private fun buildRow(id: String, date: String, category: String, amount: String, description: String): String =
        id.padEnd(ID_WIDTH) + date.padEnd(DATE_WIDTH) + category.padEnd(CATEGORY_WIDTH) +
            amount.padEnd(AMOUNT_WIDTH) + description
}
