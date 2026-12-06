package com.nuist.expense.server.service

import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeParseException

const val MAX_DESCRIPTION_LENGTH = 200
const val MAX_NOTE_LENGTH = 500
private const val MONEY_SCALE = 2

/**
 * Parses and validates a monetary amount.
 *
 * The amount must be a finite positive number with at most two decimal places.
 * The returned value is normalised to exactly two decimal places.
 */
fun parseAmount(raw: String?): BigDecimal {
    val text = raw?.trim().orEmpty()
    val number = text.toBigDecimalOrNull()
        ?: throw RequestValidationException("amount must be a valid number, got '$raw'", "amount")
    validateAmount(number, raw)
    return number.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
}

private fun validateAmount(number: BigDecimal, raw: String?) {
    if (number.signum() <= 0) {
        throw RequestValidationException("amount must be greater than zero, got '$raw'", "amount")
    }
    if (number.scale() > MONEY_SCALE) {
        throw RequestValidationException("amount can keep at most two decimal places, got '$raw'", "amount")
    }
}

/** Parses a calendar date in yyyy-MM-dd format, falling back to [default] when absent. */
fun parseDate(raw: String?, default: LocalDate): LocalDate {
    val text = raw?.trim()
    if (text.isNullOrEmpty()) return default
    return try {
        LocalDate.parse(text)
    } catch (e: DateTimeParseException) {
        throw RequestValidationException("date must use yyyy-MM-dd format, got '$raw'", "date")
    }
}

/** Validates a non-empty description within the allowed length. */
fun validateDescription(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.isEmpty()) {
        throw RequestValidationException("description must not be empty", "description")
    }
    if (text.length > MAX_DESCRIPTION_LENGTH) {
        throw RequestValidationException("description must be at most $MAX_DESCRIPTION_LENGTH characters", "description")
    }
    return text
}

/** Validates an optional note, treating a missing value as an empty note. */
fun validateNote(raw: String?): String {
    val text = raw?.trim().orEmpty()
    if (text.length > MAX_NOTE_LENGTH) {
        throw RequestValidationException("note must be at most $MAX_NOTE_LENGTH characters", "note")
    }
    return text
}
