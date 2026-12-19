package com.agentgo.datasource.client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DatabaseConnectionFailuresTest {
    @Test
    fun `hides messages that mention a password and keeps other details`() {
        val hidden = DatabaseConnectionFailures.message("PostgreSQL", IllegalStateException("password=secret"))
        val shown = DatabaseConnectionFailures.message("MySQL", IllegalStateException("Connection refused"))

        assertEquals("PostgreSQL connection failed.", hidden)
        assertEquals("MySQL connection failed: Connection refused", shown)
        assertEquals(
            "MongoDB connection failed.",
            DatabaseConnectionFailures.message("MongoDB", IllegalStateException()),
        )
        assertFalse(hidden.contains("secret"))
    }

    @Test
    fun `failed wraps the sanitized message and keeps the cause`() {
        val cause = IllegalStateException("timeout")
        val error = DatabaseConnectionFailures.failed("Elasticsearch", cause)

        assertEquals("Elasticsearch connection failed: timeout", error.message)
        assertEquals(cause, error.cause)
        assertTrue(error.responseType == "DATASOURCE-004")
    }
}
