package com.agentgo.datasource.client

import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.dto.datasource.DatabaseType
import java.sql.DriverManager
import java.util.Properties
import org.springframework.stereotype.Component

/** PostgreSQL connection test using the PostgreSQL JDBC driver. */
@Component
class PostgreSqlDatabaseConnectionClient : DatabaseConnectionClient {
    override val databaseType: DatabaseType = DatabaseType.POSTGRESQL

    override fun test(target: DatabaseConnectionTarget): DatabaseConnectionProbe {
        val properties = Properties()
        properties.setProperty("user", target.username.orEmpty())
        if (!target.password.isNullOrEmpty()) {
            properties.setProperty("password", target.password)
        }
        properties.setProperty("connectTimeout", CONNECT_TIMEOUT_SECONDS)
        properties.setProperty("sslmode", if (target.useSsl) "require" else "disable")
        val database = target.databaseName?.takeIf { it.isNotBlank() } ?: "postgres"
        val url = "jdbc:postgresql://${target.host}:${target.port}/$database"
        return try {
            DriverManager.getConnection(url, properties).use { connection ->
                connection.createStatement().use { statement ->
                    statement.queryTimeout = QUERY_TIMEOUT_SECONDS
                    statement.executeQuery("SELECT version()").use { result ->
                        if (!result.next()) {
                            throw DatabaseConnectionProbeFailedException(
                                "PostgreSQL did not return a server version.",
                            )
                        }
                        DatabaseConnectionProbe(
                            serverVersion = result.getString(1),
                            message = "PostgreSQL connection succeeded.",
                        )
                    }
                }
            }
        } catch (ex: DatabaseConnectionProbeFailedException) {
            throw ex
        } catch (ex: Exception) {
            throw DatabaseConnectionFailures.failed("PostgreSQL", ex)
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_SECONDS = "5"
        const val QUERY_TIMEOUT_SECONDS = 5

        init {
            Class.forName("org.postgresql.Driver")
        }
    }
}
