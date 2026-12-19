package com.agentgo.dto.datasource

import io.swagger.v3.oas.annotations.media.Schema
import java.time.Instant

/** API representation of a user-owned database connection. The password is never included. */
@Schema(description = "User-owned database connection returned by the databaseConnections API")
data class DatabaseConnectionResponse(
    @field:Schema(description = "Persistent connection identifier", format = "int64", requiredMode = Schema.RequiredMode.REQUIRED)
    val id: Long,
    @field:Schema(description = "Group name", example = "default", requiredMode = Schema.RequiredMode.REQUIRED)
    val groupName: String,
    @field:Schema(description = "Display name", example = "analytics-postgres", requiredMode = Schema.RequiredMode.REQUIRED)
    val name: String,
    @field:Schema(description = "Database engine", example = "POSTGRESQL", requiredMode = Schema.RequiredMode.REQUIRED)
    val databaseType: DatabaseType,
    @field:Schema(description = "Hostname or IPv4 address", example = "127.0.0.1", requiredMode = Schema.RequiredMode.REQUIRED)
    val host: String,
    @field:Schema(description = "TCP port", example = "5432", requiredMode = Schema.RequiredMode.REQUIRED)
    val port: Int,
    @field:Schema(description = "Database or MongoDB auth database", example = "analytics")
    val databaseName: String? = null,
    @field:Schema(description = "Login name", example = "agentgo")
    val username: String? = null,
    @field:Schema(
        description = "Whether a password is stored. The secret itself is never returned.",
        requiredMode = Schema.RequiredMode.REQUIRED,
    )
    val passwordConfigured: Boolean,
    @field:Schema(description = "Whether TLS is requested", requiredMode = Schema.RequiredMode.REQUIRED)
    val useSsl: Boolean,
    @field:Schema(description = "http or https", example = "http", requiredMode = Schema.RequiredMode.REQUIRED)
    val scheme: String,
    @field:Schema(description = "Whether the connection is available for later use", requiredMode = Schema.RequiredMode.REQUIRED)
    val enabled: Boolean,
    @field:Schema(description = "Last connection-test status", example = "UNKNOWN", requiredMode = Schema.RequiredMode.REQUIRED)
    val status: DatabaseConnectionStatus,
    @field:Schema(description = "Version string from the last successful test", example = "PostgreSQL 16.4")
    val serverVersion: String? = null,
    @field:Schema(description = "Timestamp of the last successful test")
    val lastTestedAt: Instant? = null,
    @field:Schema(description = "Safe message from the last failed test")
    val lastError: String? = null,
    @field:Schema(description = "Optional free-form description")
    val description: String? = null,
    @field:Schema(description = "Row creation timestamp", requiredMode = Schema.RequiredMode.REQUIRED)
    val createdAt: Instant,
    @field:Schema(description = "Row last update timestamp", requiredMode = Schema.RequiredMode.REQUIRED)
    val updatedAt: Instant,
)
