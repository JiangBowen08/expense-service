package com.nuist.expense.common.dto

import kotlinx.serialization.Serializable

/** Aggregated spending for one category within a month. */
@Serializable
data class CategorySummaryDto(
    val category: String,
    val count: Int,
    val total: String,
    val budget: String,
    val overBudget: Boolean,
)

/** The full monthly report returned by the summary endpoint. */
@Serializable
data class MonthlyReportDto(
    val month: String? = null,
    val categoryTotals: List<CategorySummaryDto>,
    val grandTotal: String,
    val expenseCount: Int,
)
