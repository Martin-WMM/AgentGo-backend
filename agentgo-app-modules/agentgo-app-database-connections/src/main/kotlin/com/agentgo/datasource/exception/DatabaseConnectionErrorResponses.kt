package com.agentgo.datasource.exception

import com.agentgo.commons.dto.http.response.CommonHttpResponse
import com.agentgo.commons.dto.http.response.status.error.ErrorResponseCodeRegistry

/** Maps database-connection failures onto the shared HTTP response envelope. */
object DatabaseConnectionErrorResponses {
    /**
     * Converts a domain failure into the response returned to API clients.
     *
     * @param exception domain failure
     * @return failed [CommonHttpResponse]
     */
    fun of(exception: DatabaseConnectionException): CommonHttpResponse<Nothing> =
        CommonHttpResponse(
            code = exception.code,
            message = exception.message,
            retryable = exception.status.is5xxServerError,
            success = false,
            responseType = exception.responseType,
            error = ErrorResponseCodeRegistry.description(exception.responseType),
        )
}
