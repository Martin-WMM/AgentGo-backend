package com.agentgo.dto.datasource

import io.swagger.v3.oas.annotations.media.Schema

/** Result of a successful draft connection test. */
@Schema(description = "Successful database connection test")
data class DatabaseConnectionTestResponse(
    @field:Schema(description = "Engine that was tested", example = "POSTGRESQL", requiredMode = Schema.RequiredMode.REQUIRED)
    val databaseType: DatabaseType,
    @field:Schema(description = "Version string reported by the server", example = "PostgreSQL 16.4")
    val serverVersion: String? = null,
    @field:Schema(description = "Safe success message", example = "PostgreSQL connection succeeded.", requiredMode = Schema.RequiredMode.REQUIRED)
    val message: String,
    @field:Schema(description = "Elapsed time of the test in milliseconds", example = "42", requiredMode = Schema.RequiredMode.REQUIRED)
    val elapsedMillis: Long,
)
