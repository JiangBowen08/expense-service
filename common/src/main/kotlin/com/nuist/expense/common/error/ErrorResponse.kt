package com.nuist.expense.common.error

import kotlinx.serialization.Serializable

/** Machine-readable error codes shared by the server and understood by the client. */
@Serializable
enum class ApiErrorCode {
    VALIDATION_ERROR,
    NOT_FOUND,
    BAD_REQUEST,
    CONFLICT,
    INTERNAL_ERROR,
    SERVICE_UNAVAILABLE,
}

/**
 * The single error body returned for every failed request.
 *
 * [field] is present for field-level validation failures so the client can show
 * which input was rejected.
 */
@Serializable
data class ErrorResponse(
    val error: ApiErrorCode,
    val message: String,
    val field: String? = null,
)
