package com.agentgo.dto.datasource

import io.swagger.v3.oas.annotations.media.Schema

/** Last known result of a database connection test. */
@Schema(description = "Last database connection test status", example = "CONNECTED")
enum class DatabaseConnectionStatus {
    UNKNOWN,
    CONNECTED,
    ERROR,
}
