package com.nuist.expense.server.api

import com.nuist.expense.common.error.ApiErrorCode
import com.nuist.expense.common.error.ErrorResponse
import com.nuist.expense.server.service.MalformedRequestException
import com.nuist.expense.server.service.RequestValidationException
import com.nuist.expense.server.service.ResourceNotFoundException
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.plugins.BadRequestException
import io.ktor.server.plugins.statuspages.StatusPages
import io.ktor.server.response.respond
import org.slf4j.LoggerFactory

/**
 * Installs a single exception boundary so every failure returns the shared
 * ErrorResponse body with the appropriate HTTP status instead of a stack trace.
 */
private val errorLogger = LoggerFactory.getLogger("ErrorHandling")

fun Application.configureErrorHandling() {
    install(StatusPages) {
        exception<RequestValidationException> { call, e ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(ApiErrorCode.VALIDATION_ERROR, e.message ?: "validation failed", e.field),
            )
        }

        exception<MalformedRequestException> { call, e ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(ApiErrorCode.BAD_REQUEST, e.message ?: "bad request"),
            )
        }

        exception<BadRequestException> { call, e ->
            call.respond(
                HttpStatusCode.BadRequest,
                ErrorResponse(ApiErrorCode.BAD_REQUEST, "request body is not valid JSON"),
            )
        }

        exception<ResourceNotFoundException> { call, e ->
            call.respond(
                HttpStatusCode.NotFound,
                ErrorResponse(ApiErrorCode.NOT_FOUND, e.message ?: "resource not found"),
            )
        }

        exception<Throwable> { call, cause ->
            errorLogger.error("unhandled error", cause)
            call.respond(
                HttpStatusCode.InternalServerError,
                ErrorResponse(ApiErrorCode.INTERNAL_ERROR, "an unexpected error occurred"),
            )
        }
    }
}
