package com.agentgo.datasource.exception

import org.springframework.http.HttpStatus

/** Raised when a connection id is unknown for the authenticated owner. */
class DatabaseConnectionNotFoundException : DatabaseConnectionException(
    code = 10351,
    responseType = "DATASOURCE-001",
    status = HttpStatus.NOT_FOUND,
    message = "The requested database connection was not found.",
)
