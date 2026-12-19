package com.agentgo.datasource.client

import com.agentgo.dto.datasource.DatabaseType

/**
 * Opens and checks one database engine.
 *
 * Each [databaseType] has exactly one implementation.
 */
interface DatabaseConnectionClient {
    val databaseType: DatabaseType

    /**
     * Opens a short-lived session and reads the server version.
     *
     * @param target normalized connection parameters
     * @return version and a safe success message
     */
    fun test(target: DatabaseConnectionTarget): DatabaseConnectionProbe
}
