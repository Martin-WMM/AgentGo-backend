package com.agentgo.datasource.mapper

import com.agentgo.datasource.entity.DatabaseConnectionEntity
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest

/** Maps between database-connection entities and API DTOs. */
interface DatabaseConnectionMapper {
    fun toResponse(entity: DatabaseConnectionEntity): DatabaseConnectionResponse

    fun toEntity(ownerUserId: String, request: DatabaseConnectionCreateRequest): DatabaseConnectionEntity

    fun applyUpdate(entity: DatabaseConnectionEntity, request: DatabaseConnectionUpdateRequest)
}
