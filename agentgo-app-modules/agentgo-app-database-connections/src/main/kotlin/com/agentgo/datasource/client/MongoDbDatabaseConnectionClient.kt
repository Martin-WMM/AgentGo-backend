package com.agentgo.datasource.client

import com.agentgo.dto.datasource.DatabaseType
import com.mongodb.MongoClientSettings
import com.mongodb.MongoCredential
import com.mongodb.ServerAddress
import com.mongodb.client.MongoClients
import java.util.concurrent.TimeUnit
import org.bson.Document
import org.springframework.stereotype.Component

/** MongoDB connection test using the MongoDB sync driver. */
@Component
class MongoDbDatabaseConnectionClient : DatabaseConnectionClient {
    override val databaseType: DatabaseType = DatabaseType.MONGODB

    override fun test(target: DatabaseConnectionTarget): DatabaseConnectionProbe {
        val settings = MongoClientSettings.builder().apply {
            applyToClusterSettings { cluster ->
                cluster.hosts(listOf(ServerAddress(target.host, target.port)))
                cluster.serverSelectionTimeout(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            }
            applyToSocketSettings { socket ->
                socket.connectTimeout(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
                socket.readTimeout(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS)
            }
            if (target.useSsl) {
                applyToSslSettings { ssl -> ssl.enabled(true) }
            }
            if (!target.username.isNullOrBlank()) {
                val authDatabase = target.databaseName?.takeIf { it.isNotBlank() } ?: "admin"
                credential(
                    MongoCredential.createCredential(
                        target.username,
                        authDatabase,
                        target.password.orEmpty().toCharArray(),
                    ),
                )
            }
        }.build()
        return try {
            MongoClients.create(settings).use { client ->
                val databaseName = target.databaseName?.takeIf { it.isNotBlank() } ?: "admin"
                client.getDatabase(databaseName).runCommand(Document("ping", 1))
                val buildInfo = client.getDatabase("admin").runCommand(Document("buildInfo", 1))
                DatabaseConnectionProbe(
                    serverVersion = buildInfo.getString("version"),
                    message = "MongoDB connection succeeded.",
                )
            }
        } catch (ex: Exception) {
            throw DatabaseConnectionFailures.failed("MongoDB", ex)
        }
    }

    private companion object {
        const val TIMEOUT_MILLIS = 5_000L
    }
}
