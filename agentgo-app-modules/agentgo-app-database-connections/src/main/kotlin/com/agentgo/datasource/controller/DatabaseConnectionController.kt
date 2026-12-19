package com.agentgo.datasource.controller

import com.agentgo.commons.dto.http.request.BatchIdsRequest
import com.agentgo.commons.dto.http.response.CommonHttpResponse
import com.agentgo.commons.dto.http.response.status.success.DatasourceResponseCodeRegistry
import com.agentgo.datasource.controller.apidoc.DatabaseConnectionControllerApiDoc
import com.agentgo.datasource.service.DatabaseConnectionService
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseConnectionTestRequest
import com.agentgo.dto.datasource.DatabaseConnectionTestResponse
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import com.agentgo.dto.datasource.DatabaseType
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.RestController

/** HTTP adapter for authenticated database connection CRUD and connection tests. */
@RestController
class DatabaseConnectionController(
    private val databaseConnectionService: DatabaseConnectionService,
) : DatabaseConnectionControllerApiDoc {
    override fun create(request: DatabaseConnectionCreateRequest): CommonHttpResponse<DatabaseConnectionResponse> =
        CommonHttpResponse(
            code = DatasourceResponseCodeRegistry.CREATED,
            responseType = DatasourceResponseCodeRegistry.CREATED_TYPE,
            message = "Database connection created",
            data = databaseConnectionService.create(request),
        )

    override fun get(id: Long): CommonHttpResponse<DatabaseConnectionResponse> =
        CommonHttpResponse(
            code = DatasourceResponseCodeRegistry.RETRIEVED,
            responseType = DatasourceResponseCodeRegistry.RETRIEVED_TYPE,
            message = "Database connection retrieved",
            data = databaseConnectionService.get(id),
        )

    override fun list(
        status: DatabaseConnectionStatus?,
        databaseType: DatabaseType?,
    ): CommonHttpResponse<List<DatabaseConnectionResponse>> =
        CommonHttpResponse(
            code = DatasourceResponseCodeRegistry.LIST_RETRIEVED,
            responseType = DatasourceResponseCodeRegistry.LIST_RETRIEVED_TYPE,
            message = "Database connections listed",
            data = databaseConnectionService.list(status, databaseType),
        )

    override fun update(
        id: Long,
        request: DatabaseConnectionUpdateRequest,
    ): CommonHttpResponse<DatabaseConnectionResponse> =
        CommonHttpResponse(
            code = DatasourceResponseCodeRegistry.UPDATED,
            responseType = DatasourceResponseCodeRegistry.UPDATED_TYPE,
            message = "Database connection updated",
            data = databaseConnectionService.update(id, request),
        )

    override fun delete(id: Long): ResponseEntity<Void> {
        databaseConnectionService.delete(id)
        return ResponseEntity.noContent().build()
    }

    override fun deleteAll(request: BatchIdsRequest): ResponseEntity<Void> {
        databaseConnectionService.deleteAll(request.ids.orEmpty())
        return ResponseEntity.noContent().build()
    }

    override fun test(id: Long): CommonHttpResponse<DatabaseConnectionResponse> =
        CommonHttpResponse(
            code = DatasourceResponseCodeRegistry.TESTED,
            responseType = DatasourceResponseCodeRegistry.TESTED_TYPE,
            message = "Database connection tested",
            data = databaseConnectionService.test(id),
        )

    override fun testDraft(
        request: DatabaseConnectionTestRequest,
    ): CommonHttpResponse<DatabaseConnectionTestResponse> =
        CommonHttpResponse(
            code = DatasourceResponseCodeRegistry.TESTED,
            responseType = DatasourceResponseCodeRegistry.TESTED_TYPE,
            message = "Database connection tested",
            data = databaseConnectionService.testDraft(request),
        )
}
