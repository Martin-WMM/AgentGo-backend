package com.agentgo.datasource.controller

import com.agentgo.commons.dto.http.response.CommonHttpResponse
import com.agentgo.datasource.exception.DatabaseConnectionErrorResponses
import com.agentgo.datasource.exception.DatabaseConnectionException
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/** Translates database-connection failures into the shared HTTP response envelope. */
@RestControllerAdvice(basePackageClasses = [DatabaseConnectionController::class])
class DatabaseConnectionExceptionHandler {
    @ExceptionHandler(DatabaseConnectionException::class)
    fun handleDatabaseConnectionException(
        exception: DatabaseConnectionException,
    ): ResponseEntity<CommonHttpResponse<Nothing>> =
        ResponseEntity.status(exception.status).body(DatabaseConnectionErrorResponses.of(exception))
}
