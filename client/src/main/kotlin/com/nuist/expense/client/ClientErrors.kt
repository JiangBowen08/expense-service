package com.nuist.expense.client

/** Base type for failures the CLI turns into a readable message instead of a stack trace. */
sealed class ClientException(message: String) : RuntimeException(message)

/** The server could not be reached or did not answer in time. */
class ServiceUnavailableException(
    message: String,
    cause: Throwable? = null,
) : ClientException(message) {
    init {
        if (cause != null) initCause(cause)
    }
}

/** The server answered, but rejected the request or reported an error. */
class ApiRequestException(
    val status: Int,
    message: String,
) : ClientException(message)

/** The command line arguments were not valid. */
class CliUsageException(message: String) : ClientException(message)
