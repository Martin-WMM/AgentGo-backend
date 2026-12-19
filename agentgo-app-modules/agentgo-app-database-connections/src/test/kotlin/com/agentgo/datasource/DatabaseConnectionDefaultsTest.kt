package com.agentgo.datasource

import com.agentgo.dto.datasource.DatabaseType
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class DatabaseConnectionDefaultsTest {
    @Test
    fun `uses the conventional port for each engine`() {
        assertEquals(5432, DatabaseConnectionDefaults.port(DatabaseType.POSTGRESQL))
        assertEquals(3306, DatabaseConnectionDefaults.port(DatabaseType.MYSQL))
        assertEquals(27017, DatabaseConnectionDefaults.port(DatabaseType.MONGODB))
        assertEquals(9200, DatabaseConnectionDefaults.port(DatabaseType.ELASTICSEARCH))
    }

    @Test
    fun `requires a database name only for relational engines`() {
        assertTrue(DatabaseConnectionDefaults.requiresDatabaseName(DatabaseType.POSTGRESQL))
        assertTrue(DatabaseConnectionDefaults.requiresDatabaseName(DatabaseType.MYSQL))
        assertFalse(DatabaseConnectionDefaults.requiresDatabaseName(DatabaseType.MONGODB))
        assertFalse(DatabaseConnectionDefaults.requiresDatabaseName(DatabaseType.ELASTICSEARCH))
    }
}
