package com.agentgo.datasource.client

import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.dto.datasource.DatabaseType
import java.sql.DriverManager
import java.util.Properties
import org.springframework.stereotype.Component

/** MySQL connection test using the MySQL JDBC driver. */
@Component
class MySqlDatabaseConnectionClient : DatabaseConnectionClient {
    override val databaseType: DatabaseType = DatabaseType.MYSQL

    override fun test(target: DatabaseConnectionTarget): DatabaseConnectionProbe {
        val properties = Properties()
        properties.setProperty("user", target.username.orEmpty())
        if (!target.password.isNullOrEmpty()) {
            properties.setProperty("password", target.password)
        }
        val ssl = if (target.useSsl) "true" else "false"
        val publicKeyRetrieval = if (target.useSsl) "false" else "true"
        val url = "jdbc:mysql://${target.host}:${target.port}/${target.databaseName}" +
            "?connectTimeout=5000&socketTimeout=5000&useSSL=$ssl&requireSSL=$ssl" +
            "&allowPublicKeyRetrieval=$publicKeyRetrieval"
        return try {
            DriverManager.getConnection(url, properties).use { connection ->
                connection.createStatement().use { statement ->
                    statement.queryTimeout = QUERY_TIMEOUT_SECONDS
                    statement.executeQuery("SELECT VERSION()").use { result ->
                        if (!result.next()) {
                            throw DatabaseConnectionProbeFailedException("MySQL did not return a server version.")
                        }
                        DatabaseConnectionProbe(
                            serverVersion = result.getString(1),
                            message = "MySQL connection succeeded.",
                        )
                    }
                }
            }
        } catch (ex: DatabaseConnectionProbeFailedException) {
            throw ex
        } catch (ex: Exception) {
            throw DatabaseConnectionFailures.failed("MySQL", ex)
        }
    }

    private companion object {
        const val QUERY_TIMEOUT_SECONDS = 5

        init {
            Class.forName("com.mysql.cj.jdbc.Driver")
        }
    }
}
