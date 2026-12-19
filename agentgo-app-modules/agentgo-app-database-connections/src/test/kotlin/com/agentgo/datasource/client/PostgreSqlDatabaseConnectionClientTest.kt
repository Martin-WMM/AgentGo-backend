package com.agentgo.datasource.client

import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.dto.datasource.DatabaseType
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class PostgreSqlDatabaseConnectionClientTest {
    private val client = PostgreSqlDatabaseConnectionClient()

    @Test
    fun `reports a refused connection without echoing the password`() {
        val error = assertFailsWith<DatabaseConnectionProbeFailedException> {
            client.test(refusedTarget(DatabaseType.POSTGRESQL, "analytics"))
        }

        assertFalse(error.message.contains("s3cret-password"))
    }
}
