package com.agentgo.datasource.controller

import com.agentgo.datasource.exception.DatabaseConnectionErrorResponses
import com.agentgo.datasource.exception.DatabaseConnectionException
import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.springframework.http.HttpStatus

class DatabaseConnectionExceptionHandlerTest {
    private val handler = DatabaseConnectionExceptionHandler()

    @Test
    fun `maps a connection exception onto the shared error envelope`() {
        val response = handler.handleDatabaseConnectionException(
            DatabaseConnectionException(
                code = 10351,
                responseType = "DATASOURCE-001",
                status = HttpStatus.NOT_FOUND,
                message = "missing",
            ),
        )

        assertEquals(HttpStatus.NOT_FOUND, response.statusCode)
        assertEquals(10351, response.body?.code)
        assertEquals("DATASOURCE-001", response.body?.responseType)
        assertEquals("missing", response.body?.message)
        assertFalse(response.body?.success == true)
    }

    @Test
    fun `marks a failed connection test as retryable`() {
        val envelope = DatabaseConnectionErrorResponses.of(DatabaseConnectionProbeFailedException("down"))

        assertTrue(envelope.retryable)
        assertFalse(envelope.success)
        assertEquals("DATASOURCE-004", envelope.responseType)
    }
}
