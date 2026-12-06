package com.nuist.expense.server.service

import com.nuist.expense.common.model.Category
import java.math.BigDecimal
import java.time.Instant
import java.time.LocalDate

/**
 * The server-side domain representation of an expense.
 *
 * It stays independent of both the JSON DTOs and the relational rows, so the
 * service logic can be tested without the web or database layers.
 */
data class ExpenseRecord(
    val id: Long,
    val description: String,
    val amount: BigDecimal,
    val category: Category,
    val date: LocalDate,
    val note: String,
    val createdAt: Instant,
)
