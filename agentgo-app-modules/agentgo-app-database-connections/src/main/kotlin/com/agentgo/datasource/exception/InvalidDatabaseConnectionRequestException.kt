package com.agentgo.datasource.exception

import org.springframework.http.HttpStatus

/**
 * Raised when create, update, or test payloads fail domain validation.
 *
 * @param message safe client-facing validation message
 */
class InvalidDatabaseConnectionRequestException(
    message: String = "The database connection request is invalid.",
) : DatabaseConnectionException(
    code = 10352,
    responseType = "DATASOURCE-002",
    status = HttpStatus.BAD_REQUEST,
    message = message,
)
