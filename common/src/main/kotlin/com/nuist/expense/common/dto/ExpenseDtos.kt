package com.nuist.expense.common.dto

import kotlinx.serialization.Serializable

/**
 * An expense as returned by the API.
 *
 * Monetary amounts and dates are transmitted as text to keep the value exact
 * and to avoid floating-point rounding on the wire.
 */
@Serializable
data class ExpenseDto(
    val id: Long,
    val description: String,
    val amount: String,
    val category: String,
    val date: String,
    val note: String = "",
    val createdAt: String,
)

/** Body for creating an expense; date and note are optional. */
@Serializable
data class CreateExpenseRequest(
    val description: String? = null,
    val amount: String? = null,
    val category: String? = null,
    val date: String? = null,
    val note: String? = null,
)

/** Body for updating an expense; every field is optional and only changed fields are sent. */
@Serializable
data class UpdateExpenseRequest(
    val description: String? = null,
    val amount: String? = null,
    val category: String? = null,
    val date: String? = null,
    val note: String? = null,
)
