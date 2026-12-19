package com.agentgo.datasource.client

import com.agentgo.dto.datasource.DatabaseType

import org.springframework.stereotype.Component

/**
 * Resolves the single client registered for a [DatabaseType].
 *
 * @param clients every engine client present in the application context
 */
@Component
class DatabaseConnectionClientRegistry(
    clients: List<DatabaseConnectionClient>,
) {
    private val clientsByType: Map<DatabaseType, DatabaseConnectionClient> =
        clients.associateBy { it.databaseType }

    init {
        val missing = DatabaseType.entries.filter { type -> type !in clientsByType }
        check(missing.isEmpty()) { "Database connection clients are missing for $missing." }
    }

    /**
     * Returns the client that implements [databaseType].
     *
     * @param databaseType selected engine
     * @return the matching client
     */
    fun clientFor(databaseType: DatabaseType): DatabaseConnectionClient =
        clientsByType.getValue(databaseType)
}
