package com.agentgo.datasource.exception

import org.springframework.http.HttpStatus

/** Raised when the authenticated user already has a connection with the same group and name. */
class DuplicateDatabaseConnectionNameException : DatabaseConnectionException(
    code = 10353,
    responseType = "DATASOURCE-003",
    status = HttpStatus.CONFLICT,
    message = "A database connection with this group and name already exists.",
)
