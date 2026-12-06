package com.nuist.expense.server.service

/** Base class for expected application errors that map to a defined HTTP response. */
sealed class ApiException(
    message: String,
    val field: String? = null,
) : RuntimeException(message)

/** A request failed input validation; maps to HTTP 400. */
class RequestValidationException(
    message: String,
    field: String? = null,
) : ApiException(message, field)

/** The requested resource does not exist; maps to HTTP 404. */
class ResourceNotFoundException(message: String) : ApiException(message)

/** The request body could not be read or was malformed; maps to HTTP 400. */
class MalformedRequestException(message: String) : ApiException(message)
