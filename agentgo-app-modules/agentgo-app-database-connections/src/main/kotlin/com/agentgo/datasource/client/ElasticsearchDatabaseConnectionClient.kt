package com.agentgo.datasource.client

import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.dto.datasource.DatabaseType
import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.module.kotlin.jacksonObjectMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import java.util.Base64
import java.util.concurrent.ExecutorService
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.stereotype.Component

/** Elasticsearch connection test using the HTTP cluster root endpoint. */
@Component
class ElasticsearchDatabaseConnectionClient(
    @param:Qualifier("databaseConnectionProbeExecutor")
    private val probeExecutor: ExecutorService,
) : DatabaseConnectionClient {
    override val databaseType: DatabaseType = DatabaseType.ELASTICSEARCH

    override fun test(target: DatabaseConnectionTarget): DatabaseConnectionProbe {
        val scheme = if (target.useSsl) "https" else target.scheme.ifBlank { "http" }
        val uri = URI(scheme, null, target.host, target.port, "/", null, null)
        val requestBuilder = HttpRequest.newBuilder(uri)
            .timeout(Duration.ofSeconds(TIMEOUT_SECONDS))
            .header("Accept", "application/json")
            .GET()
        if (!target.username.isNullOrBlank()) {
            val token = Base64.getEncoder().encodeToString(
                "${target.username}:${target.password.orEmpty()}".toByteArray(Charsets.UTF_8),
            )
            requestBuilder.header("Authorization", "Basic $token")
        }
        return try {
            val client = HttpClient.newBuilder()
                .executor(probeExecutor)
                .connectTimeout(Duration.ofSeconds(TIMEOUT_SECONDS))
                .followRedirects(HttpClient.Redirect.NEVER)
                .build()
            val response = client.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString())
            if (response.statusCode() !in 200..299) {
                throw DatabaseConnectionFailures.failed(
                    "Elasticsearch",
                    IllegalStateException("HTTP ${response.statusCode()}"),
                )
            }
            DatabaseConnectionProbe(
                serverVersion = readVersion(response.body()),
                message = "Elasticsearch connection succeeded.",
            )
        } catch (ex: DatabaseConnectionProbeFailedException) {
            throw ex
        } catch (ex: Exception) {
            throw DatabaseConnectionFailures.failed("Elasticsearch", ex)
        }
    }

    private fun readVersion(body: String): String? =
        try {
            val version: JsonNode? = objectMapper.readTree(body).path("version").path("number")
            version?.asText()?.takeIf { it.isNotBlank() && it != "null" }
        } catch (_: Exception) {
            null
        }

    private companion object {
        const val TIMEOUT_SECONDS = 5L
        val objectMapper = jacksonObjectMapper()
    }
}
