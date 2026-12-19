package com.agentgo.datasource.exception

import org.springframework.http.HttpStatus

/**
 * Raised when a connection test cannot reach the configured server.
 *
 * @param message safe client-facing failure message that must not include secrets
 * @param cause underlying driver or HTTP failure, kept off the response body
 */
class DatabaseConnectionProbeFailedException(
    message: String = "Unable to connect to the database.",
    cause: Throwable? = null,
) : DatabaseConnectionException(
    code = 10354,
    responseType = "DATASOURCE-004",
    status = HttpStatus.BAD_GATEWAY,
    message = message,
    cause = cause,
)
