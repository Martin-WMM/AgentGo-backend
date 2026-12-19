package com.agentgo.datasource.client

import com.agentgo.dto.datasource.DatabaseType

/**
 * Connection parameters passed to a single engine client.
 *
 * @property password may be null. Callers must not log this value.
 */
data class DatabaseConnectionTarget(
    val databaseType: DatabaseType,
    val host: String,
    val port: Int,
    val databaseName: String?,
    val username: String?,
    val password: String?,
    val useSsl: Boolean,
    val scheme: String,
)
