package com.agentgo.datasource.controller.apidoc

import com.agentgo.commons.api.ApiPaths
import com.agentgo.commons.dto.http.request.BatchIdsRequest
import com.agentgo.commons.dto.http.response.CommonHttpResponse
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseConnectionTestRequest
import com.agentgo.dto.datasource.DatabaseConnectionTestResponse
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import com.agentgo.dto.datasource.DatabaseType
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.enums.ParameterIn
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam

/**
 * Springdoc contract for authenticated database connection management.
 *
 * PostgreSQL, MySQL, MongoDB, and Elasticsearch each use their own connection
 * client. Passwords are write-only. Ownership comes from the authentication context.
 */
@Tag(
    name = "Database Connections",
    description = "Versioned user-owned database connections at /api/v1/databaseConnections. " +
        "Supported engines are POSTGRESQL, MYSQL, MONGODB, and ELASTICSEARCH. " +
        "groupName, name, and creator are unique (HTTP 409, DATASOURCE-003). " +
        "Passwords are never returned. Draft tests use POST /test. Saved tests use POST /{id}/test. " +
        "Success codes are 10300 through 10305. DATASOURCE-001 is not found, DATASOURCE-002 is invalid, " +
        "DATASOURCE-004 is a failed connection test. Missing authentication uses AUTH-002.",
)
@RequestMapping(ApiPaths.V1_DATABASE_CONNECTIONS)
interface DatabaseConnectionControllerApiDoc {
    @Operation(summary = "Create a database connection for the authenticated user")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Database connection created", useReturnTypeSchema = true),
            ApiResponse(responseCode = "400", description = "Invalid database connection request"),
            ApiResponse(responseCode = "401", description = "Authentication required"),
            ApiResponse(responseCode = "409", description = "Duplicate connection name"),
        ],
    )
    @PostMapping
    fun create(@RequestBody request: DatabaseConnectionCreateRequest): CommonHttpResponse<DatabaseConnectionResponse>

    @Operation(summary = "Get one database connection owned by the authenticated user")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Database connection retrieved", useReturnTypeSchema = true),
            ApiResponse(responseCode = "401", description = "Authentication required"),
            ApiResponse(responseCode = "404", description = "Database connection not found"),
        ],
    )
    @GetMapping("/{id}")
    fun get(
        @Parameter(description = "Database connection identifier", `in` = ParameterIn.PATH, required = true)
        @PathVariable("id") id: Long,
    ): CommonHttpResponse<DatabaseConnectionResponse>

    @Operation(summary = "List database connections owned by the authenticated user")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Database connections listed", useReturnTypeSchema = true),
            ApiResponse(responseCode = "401", description = "Authentication required"),
        ],
    )
    @GetMapping
    fun list(
        @Parameter(description = "Optional status filter", `in` = ParameterIn.QUERY)
        @RequestParam(name = "status", required = false) status: DatabaseConnectionStatus?,
        @Parameter(description = "Optional engine filter", `in` = ParameterIn.QUERY)
        @RequestParam(name = "databaseType", required = false) databaseType: DatabaseType?,
    ): CommonHttpResponse<List<DatabaseConnectionResponse>>

    @Operation(summary = "Replace a database connection owned by the authenticated user")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Database connection updated", useReturnTypeSchema = true),
            ApiResponse(responseCode = "400", description = "Invalid database connection request"),
            ApiResponse(responseCode = "401", description = "Authentication required"),
            ApiResponse(responseCode = "404", description = "Database connection not found"),
            ApiResponse(responseCode = "409", description = "Duplicate connection name"),
        ],
    )
    @PutMapping("/{id}")
    fun update(
        @Parameter(description = "Database connection identifier", `in` = ParameterIn.PATH, required = true)
        @PathVariable("id") id: Long,
        @RequestBody request: DatabaseConnectionUpdateRequest,
    ): CommonHttpResponse<DatabaseConnectionResponse>

    @Operation(summary = "Delete a database connection owned by the authenticated user")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Database connection deleted"),
            ApiResponse(responseCode = "401", description = "Authentication required (AUTH-002)"),
            ApiResponse(responseCode = "404", description = "Database connection not found (DATASOURCE-001)"),
        ],
    )
    @DeleteMapping("/{id}")
    fun delete(
        @Parameter(description = "Database connection identifier", `in` = ParameterIn.PATH, required = true)
        @PathVariable("id") id: Long,
    ): ResponseEntity<Void>

    @Operation(
        summary = "Delete database connections owned by the authenticated user",
        description = "Deletes every listed connection in one transaction and returns HTTP 204. " +
            "An empty list, more than 100 ids, a non-positive id, or any missing id rejects the " +
            "request and deletes nothing.",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "204", description = "Database connections deleted"),
            ApiResponse(responseCode = "400", description = "Invalid id list (DATASOURCE-002)"),
            ApiResponse(responseCode = "401", description = "Authentication required (AUTH-002)"),
            ApiResponse(responseCode = "404", description = "Database connection not found (DATASOURCE-001)"),
        ],
    )
    @PostMapping("/batch-delete")
    fun deleteAll(@RequestBody request: BatchIdsRequest): ResponseEntity<Void>

    @Operation(summary = "Test a saved database connection and store the result")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Database connection tested", useReturnTypeSchema = true),
            ApiResponse(responseCode = "401", description = "Authentication required"),
            ApiResponse(responseCode = "404", description = "Database connection not found"),
            ApiResponse(responseCode = "502", description = "Connection test failed"),
        ],
    )
    @PostMapping("/{id}/test")
    fun test(
        @Parameter(description = "Database connection identifier", `in` = ParameterIn.PATH, required = true)
        @PathVariable("id") id: Long,
    ): CommonHttpResponse<DatabaseConnectionResponse>

    @Operation(
        summary = "Test connection fields without requiring a prior save",
        description = "Uses the body as the connection target. A blank password with id borrows the " +
            "stored secret. The saved status changes only when the tested fields match that row.",
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "Draft connection tested", useReturnTypeSchema = true),
            ApiResponse(responseCode = "400", description = "Invalid connection fields"),
            ApiResponse(responseCode = "401", description = "Authentication required"),
            ApiResponse(responseCode = "404", description = "Saved connection was not found"),
            ApiResponse(responseCode = "502", description = "Connection test failed"),
        ],
    )
    @PostMapping("/test")
    fun testDraft(
        @RequestBody request: DatabaseConnectionTestRequest,
    ): CommonHttpResponse<DatabaseConnectionTestResponse>
}
