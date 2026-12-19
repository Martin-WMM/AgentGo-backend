package com.agentgo.dto.datasource

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatabaseConnectionDtoTest {
    @Test
    fun `requests keep the fields needed to open a connection`() {
        val create = DatabaseConnectionCreateRequest().apply {
            groupName = "ops"
            name = "analytics"
            databaseType = DatabaseType.POSTGRESQL
            host = "db.example.com"
            port = 5432
            databaseName = "analytics"
            username = "agentgo"
            password = "secret"
            useSsl = true
            scheme = "https"
            enabled = true
            description = "warehouse"
        }
        val update = DatabaseConnectionUpdateRequest().apply {
            name = create.name
            databaseType = create.databaseType
            host = create.host
            port = null
            password = null
        }
        val draft = DatabaseConnectionTestRequest().apply {
            id = 7L
            databaseType = DatabaseType.ELASTICSEARCH
            host = "search.internal"
            scheme = "https"
        }

        assertEquals("analytics", create.name)
        assertEquals("ops", create.groupName)
        assertEquals(DatabaseType.POSTGRESQL, create.databaseType)
        assertEquals("db.example.com", create.host)
        assertEquals(5432, create.port)
        assertEquals("analytics", create.databaseName)
        assertEquals("agentgo", create.username)
        assertEquals("secret", create.password)
        assertEquals(true, create.useSsl)
        assertEquals("https", create.scheme)
        assertEquals(true, create.enabled)
        assertEquals("warehouse", create.description)

        assertEquals(create.name, update.name)
        assertEquals(create.databaseType, update.databaseType)
        assertEquals(create.host, update.host)
        assertNull(update.port)
        assertNull(update.password)
        assertEquals("", update.groupName)
        assertNull(update.databaseName)
        assertNull(update.username)
        assertEquals(false, update.useSsl)
        assertNull(update.scheme)
        assertEquals(true, update.enabled)
        assertNull(update.description)

        assertEquals(7L, draft.id)
        assertEquals(DatabaseType.ELASTICSEARCH, draft.databaseType)
        assertEquals("search.internal", draft.host)
        assertNull(draft.port)
        assertNull(draft.databaseName)
        assertNull(draft.username)
        assertNull(draft.password)
        assertEquals(false, draft.useSsl)
        assertEquals("https", draft.scheme)
        assertTrue(DatabaseType.entries.contains(DatabaseType.MONGODB))
        assertEquals(DatabaseConnectionStatus.ERROR, DatabaseConnectionStatus.valueOf("ERROR"))
    }

    @Test
    fun `response and test result support equality`() {
        val createdAt = Instant.parse("2026-01-01T00:00:00Z")
        val response = DatabaseConnectionResponse(
            id = 1L,
            groupName = "default",
            name = "analytics",
            databaseType = DatabaseType.MYSQL,
            host = "127.0.0.1",
            port = 3306,
            passwordConfigured = true,
            useSsl = false,
            scheme = "http",
            enabled = true,
            status = DatabaseConnectionStatus.UNKNOWN,
            createdAt = createdAt,
            updatedAt = createdAt,
        )
        val tested = DatabaseConnectionTestResponse(
            databaseType = DatabaseType.MYSQL,
            serverVersion = "8.4",
            message = "MySQL connection succeeded.",
            elapsedMillis = 15,
        )

        assertEquals(response, response.copy())
        assertEquals(response.hashCode(), response.copy().hashCode())
        assertEquals(1L, response.id)
        assertEquals("default", response.groupName)
        assertEquals("analytics", response.name)
        assertEquals(DatabaseType.MYSQL, response.databaseType)
        assertEquals("127.0.0.1", response.host)
        assertEquals(3306, response.port)
        assertNull(response.databaseName)
        assertNull(response.username)
        assertEquals(true, response.passwordConfigured)
        assertEquals(false, response.useSsl)
        assertEquals("http", response.scheme)
        assertEquals(true, response.enabled)
        assertEquals(DatabaseConnectionStatus.UNKNOWN, response.status)
        assertNull(response.serverVersion)
        assertNull(response.lastTestedAt)
        assertNull(response.lastError)
        assertNull(response.description)
        assertEquals(createdAt, response.createdAt)
        assertEquals(createdAt, response.updatedAt)
        assertEquals(DatabaseType.MYSQL, tested.databaseType)
        assertEquals("8.4", tested.serverVersion)
        assertEquals("MySQL connection succeeded.", tested.message)
        assertEquals(15L, tested.elapsedMillis)
        assertNotEquals(tested, tested.copy(elapsedMillis = 16))
        assertEquals(tested, tested.copy())
        assertTrue(response.toString().contains("analytics"))
        assertTrue(tested.toString().contains("MySQL"))
    }
}
