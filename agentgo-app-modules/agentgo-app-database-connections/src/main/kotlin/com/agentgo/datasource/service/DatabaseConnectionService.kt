package com.agentgo.datasource.service

import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseConnectionTestRequest
import com.agentgo.dto.datasource.DatabaseConnectionTestResponse
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import com.agentgo.dto.datasource.DatabaseType

/**
 * User-owned database connection lifecycle.
 *
 * Ownership always comes from the authenticated principal. Connection tests
 * delegate to the client registered for the selected [DatabaseType].
 */
interface DatabaseConnectionService {
    /**
     * Stores a connection for the authenticated user.
     *
     * @param request normalized by the implementation
     * @return the stored connection without its password
     */
    fun create(request: DatabaseConnectionCreateRequest): DatabaseConnectionResponse

    /**
     * Loads one connection owned by the caller.
     *
     * @param id connection identifier
     * @return the connection without its password
     */
    fun get(id: Long): DatabaseConnectionResponse

    /**
     * Lists the caller's connections, newest update first.
     *
     * @param status optional status filter
     * @param databaseType optional engine filter
     * @return matching connections
     */
    fun list(
        status: DatabaseConnectionStatus?,
        databaseType: DatabaseType?,
    ): List<DatabaseConnectionResponse>

    /**
     * Replaces a connection. A blank password keeps the stored secret.
     *
     * @param id connection identifier
     * @param request replacement fields
     * @return the updated connection
     */
    fun update(id: Long, request: DatabaseConnectionUpdateRequest): DatabaseConnectionResponse

    /**
     * Deletes one connection owned by the caller.
     *
     * @param id connection identifier
     */
    fun delete(id: Long)

    /**
     * Deletes every listed connection in one transaction.
     *
     * @param ids distinct positive identifiers
     */
    fun deleteAll(ids: List<Long>)

    /**
     * Tests the stored connection and records the result.
     *
     * @param id connection identifier
     * @return the connection after the test
     */
    fun test(id: Long): DatabaseConnectionResponse

    /**
     * Tests the supplied fields without requiring a save.
     *
     * When [request] includes an id and a blank password, the stored password is
     * used. The saved status is updated only when the tested fields match that row.
     *
     * @param request draft connection fields
     * @return the successful test
     */
    fun testDraft(request: DatabaseConnectionTestRequest): DatabaseConnectionTestResponse
}
