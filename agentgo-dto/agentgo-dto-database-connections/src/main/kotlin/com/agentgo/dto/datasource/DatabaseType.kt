package com.agentgo.dto.datasource

import io.swagger.v3.oas.annotations.media.Schema

/**
 * External database engine supported by connection management.
 *
 * Each value has exactly one connection client in the backend.
 */
@Schema(description = "External database engine", example = "POSTGRESQL")
enum class DatabaseType {
    POSTGRESQL,
    MYSQL,
    MONGODB,
    ELASTICSEARCH,
}
