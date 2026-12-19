package com.agentgo.datasource.client

import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.dto.datasource.DatabaseType
import java.util.concurrent.AbstractExecutorService
import java.util.concurrent.TimeUnit
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

class ElasticsearchDatabaseConnectionClientTest {
    private val client = ElasticsearchDatabaseConnectionClient(DirectExecutorService())

    @Test
    fun `reports a refused connection without echoing the password`() {
        val error = assertFailsWith<DatabaseConnectionProbeFailedException> {
            client.test(refusedTarget(DatabaseType.ELASTICSEARCH, null).copy(scheme = "http"))
        }

        assertFalse(error.message.contains("s3cret-password"))
    }

    private class DirectExecutorService : AbstractExecutorService() {
        @Volatile
        private var stopped = false

        override fun execute(command: Runnable) {
            command.run()
        }

        override fun shutdown() {
            stopped = true
        }

        override fun shutdownNow(): List<Runnable> {
            stopped = true
            return emptyList()
        }

        override fun isShutdown(): Boolean = stopped

        override fun isTerminated(): Boolean = stopped

        override fun awaitTermination(timeout: Long, unit: TimeUnit): Boolean = true
    }
}
