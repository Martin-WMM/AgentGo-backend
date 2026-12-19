package com.agentgo.datasource.mapper

import com.agentgo.datasource.entity.DatabaseConnectionEntity
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import org.springframework.stereotype.Component

/** Default [DatabaseConnectionMapper]. Passwords are stored and never copied into responses. */
@Component
class DatabaseConnectionMapperImpl : DatabaseConnectionMapper {
    override fun toResponse(entity: DatabaseConnectionEntity): DatabaseConnectionResponse =
        DatabaseConnectionResponse(
            id = requireNotNull(entity.id) { "Persisted database connection must have an identifier." },
            groupName = entity.groupName,
            name = entity.name,
            databaseType = entity.databaseType,
            host = entity.host,
            port = entity.port,
            databaseName = entity.databaseName,
            username = entity.username,
            passwordConfigured = !entity.password.isNullOrBlank(),
            useSsl = entity.useSsl,
            scheme = entity.scheme,
            enabled = entity.enabled,
            status = entity.status,
            serverVersion = entity.serverVersion,
            lastTestedAt = entity.lastTestedAt,
            lastError = entity.lastError,
            description = entity.description,
            createdAt = requireNotNull(entity.createdAt) {
                "Persisted database connection must have a creation timestamp."
            },
            updatedAt = requireNotNull(entity.updatedAt) {
                "Persisted database connection must have an update timestamp."
            },
        )

    override fun toEntity(
        ownerUserId: String,
        request: DatabaseConnectionCreateRequest,
    ): DatabaseConnectionEntity =
        DatabaseConnectionEntity(
            ownerUserId = ownerUserId,
            groupName = request.groupName,
            name = request.name,
            databaseType = checkNotNull(request.databaseType),
            host = request.host,
            port = checkNotNull(request.port),
            databaseName = request.databaseName,
            username = request.username,
            password = request.password,
            useSsl = request.useSsl == true,
            scheme = request.scheme ?: "http",
            enabled = request.enabled != false,
            description = request.description,
        )

    override fun applyUpdate(entity: DatabaseConnectionEntity, request: DatabaseConnectionUpdateRequest) {
        entity.groupName = request.groupName
        entity.name = request.name
        entity.databaseType = checkNotNull(request.databaseType)
        entity.host = request.host
        entity.port = checkNotNull(request.port)
        entity.databaseName = request.databaseName
        entity.username = request.username
        if (request.password != null) {
            entity.password = request.password
        }
        entity.useSsl = request.useSsl == true
        entity.scheme = request.scheme ?: "http"
        entity.enabled = request.enabled != false
        entity.description = request.description
    }
}
