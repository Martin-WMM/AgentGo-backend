package com.agentgo.datasource

import com.agentgo.dto.datasource.DatabaseType

/** Engine defaults shared by validation and the connection form. */
object DatabaseConnectionDefaults {
    /**
     * Returns the conventional TCP port for [databaseType].
     *
     * @param databaseType selected engine
     * @return default port
     */
    fun port(databaseType: DatabaseType): Int = when (databaseType) {
        DatabaseType.POSTGRESQL -> POSTGRESQL_PORT
        DatabaseType.MYSQL -> MYSQL_PORT
        DatabaseType.MONGODB -> MONGODB_PORT
        DatabaseType.ELASTICSEARCH -> ELASTICSEARCH_PORT
    }

    /**
     * Returns whether a database name is required before a connection can be opened.
     *
     * @param databaseType selected engine
     * @return true for PostgreSQL and MySQL
     */
    fun requiresDatabaseName(databaseType: DatabaseType): Boolean =
        databaseType == DatabaseType.POSTGRESQL || databaseType == DatabaseType.MYSQL

    private const val POSTGRESQL_PORT = 5432
    private const val MYSQL_PORT = 3306
    private const val MONGODB_PORT = 27017
    private const val ELASTICSEARCH_PORT = 9200
}
