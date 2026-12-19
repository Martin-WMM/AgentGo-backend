package com.agentgo.datasource.mapper

import com.agentgo.datasource.entity.DatabaseConnectionEntity
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import com.agentgo.dto.datasource.DatabaseType
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DatabaseConnectionMapperImplTest {
    private val mapper = DatabaseConnectionMapperImpl()

    @Test
    fun `response reports that a password exists without returning it`() {
        val response = mapper.toResponse(entity(password = "secret"))

        assertTrue(response.passwordConfigured)
        assertEquals(DatabaseType.MYSQL, response.databaseType)
        assertEquals("8.4.0", response.serverVersion)
        assertFalse(response.toString().contains("secret"))
    }

    @Test
    fun `response reports a missing password`() {
        assertFalse(mapper.toResponse(entity(password = null)).passwordConfigured)
    }

    @Test
    fun `create entity copies the secret and update keeps a blank password`() {
        val request = DatabaseConnectionCreateRequest().apply {
            groupName = "ops"
            name = "billing"
            databaseType = DatabaseType.MYSQL
            host = "mysql.internal"
            port = 3306
            databaseName = "billing"
            username = "app"
            password = "secret"
            useSsl = true
            scheme = "https"
            enabled = false
            description = "billing db"
        }

        val created = mapper.toEntity("ada", request)
        assertEquals("secret", created.password)
        assertEquals("ada", created.ownerUserId)
        assertFalse(created.enabled)
        assertEquals("https", created.scheme)

        val update = DatabaseConnectionUpdateRequest().apply {
            groupName = "ops"
            name = "billing-renamed"
            databaseType = DatabaseType.MYSQL
            host = "mysql.internal"
            port = 3306
            databaseName = "billing"
            username = "app"
            password = null
            enabled = true
        }
        mapper.applyUpdate(created, update)

        assertEquals("secret", created.password)
        assertEquals("billing-renamed", created.name)
        assertTrue(created.enabled)
        assertNull(created.description)
    }

    private fun entity(password: String?) = DatabaseConnectionEntity(
        id = 3L,
        ownerUserId = "ada",
        groupName = "ops",
        name = "billing",
        databaseType = DatabaseType.MYSQL,
        host = "mysql.internal",
        port = 3306,
        databaseName = "billing",
        username = "app",
        password = password,
        useSsl = true,
        scheme = "https",
        enabled = true,
        status = DatabaseConnectionStatus.CONNECTED,
        serverVersion = "8.4.0",
        lastTestedAt = Instant.parse("2026-03-01T00:00:00Z"),
        description = "billing db",
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-02-01T00:00:00Z"),
    )
}
