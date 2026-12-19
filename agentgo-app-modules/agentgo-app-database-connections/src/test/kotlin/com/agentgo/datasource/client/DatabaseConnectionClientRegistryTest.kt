package com.agentgo.datasource.client

import com.agentgo.dto.datasource.DatabaseType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class DatabaseConnectionClientRegistryTest {
    @Test
    fun `returns the client registered for each engine`() {
        val clients = DatabaseType.entries.map { type -> FakeClient(type) }
        val registry = DatabaseConnectionClientRegistry(clients)

        DatabaseType.entries.forEach { type ->
            assertEquals(type, registry.clientFor(type).databaseType)
        }
    }

    @Test
    fun `refuses to start when an engine has no client`() {
        val error = assertFailsWith<IllegalStateException> {
            DatabaseConnectionClientRegistry(listOf(FakeClient(DatabaseType.POSTGRESQL)))
        }

        assertTrue(error.message.orEmpty().contains("MYSQL"))
    }

    @Test
    fun `target and probe values keep their fields`() {
        val target = DatabaseConnectionTarget(
            databaseType = DatabaseType.MONGODB,
            host = "mongo.internal",
            port = 27017,
            databaseName = "app",
            username = "agentgo",
            password = "secret",
            useSsl = true,
            scheme = "http",
        )
        val probe = DatabaseConnectionProbe("7.0.0", "MongoDB connection succeeded.")

        assertEquals(target, target.copy())
        assertEquals(probe, probe.copy(serverVersion = "7.0.0"))
        assertNotEquals(probe, probe.copy(message = "other"))
        assertTrue(target.toString().isNotBlank())
    }

    private class FakeClient(override val databaseType: DatabaseType) : DatabaseConnectionClient {
        override fun test(target: DatabaseConnectionTarget): DatabaseConnectionProbe =
            DatabaseConnectionProbe(null, databaseType.name)
    }
}
