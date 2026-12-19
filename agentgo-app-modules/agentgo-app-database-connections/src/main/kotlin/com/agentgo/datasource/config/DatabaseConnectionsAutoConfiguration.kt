package com.agentgo.datasource.config

import com.agentgo.commons.dto.http.response.status.error.ExceptionResponseCodeRegistry
import com.agentgo.datasource.client.DatabaseConnectionClientRegistry
import com.agentgo.datasource.client.ElasticsearchDatabaseConnectionClient
import com.agentgo.datasource.client.MongoDbDatabaseConnectionClient
import com.agentgo.datasource.client.MySqlDatabaseConnectionClient
import com.agentgo.datasource.client.PostgreSqlDatabaseConnectionClient
import com.agentgo.datasource.controller.DatabaseConnectionController
import com.agentgo.datasource.controller.DatabaseConnectionExceptionHandler
import com.agentgo.datasource.exception.DatabaseConnectionNotFoundException
import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.datasource.exception.DuplicateDatabaseConnectionNameException
import com.agentgo.datasource.exception.InvalidDatabaseConnectionRequestException
import com.agentgo.datasource.mapper.DatabaseConnectionMapperImpl
import com.agentgo.datasource.repository.DatabaseConnectionRepository
import com.agentgo.datasource.security.AuthenticatedUserIdResolver
import com.agentgo.datasource.service.impl.DatabaseConnectionServiceImpl
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ExecutorService
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.persistence.autoconfigure.EntityScan
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.data.jpa.repository.config.EnableJpaRepositories

/**
 * Auto-configuration entry point for user-owned database connections.
 */
@AutoConfiguration
@EntityScan(basePackageClasses = [com.agentgo.datasource.entity.DatabaseConnectionEntity::class])
@EnableJpaRepositories(basePackageClasses = [DatabaseConnectionRepository::class])
@Import(
    DatabaseConnectionController::class,
    DatabaseConnectionExceptionHandler::class,
    DatabaseConnectionMapperImpl::class,
    DatabaseConnectionServiceImpl::class,
    PostgreSqlDatabaseConnectionClient::class,
    MySqlDatabaseConnectionClient::class,
    MongoDbDatabaseConnectionClient::class,
    ElasticsearchDatabaseConnectionClient::class,
    DatabaseConnectionClientRegistry::class,
    AuthenticatedUserIdResolver::class,
)
class DatabaseConnectionsAutoConfiguration {
    init {
        ExceptionResponseCodeRegistry.register<DatabaseConnectionNotFoundException>(10351, "DATASOURCE-001")
        ExceptionResponseCodeRegistry.register<InvalidDatabaseConnectionRequestException>(10352, "DATASOURCE-002")
        ExceptionResponseCodeRegistry.register<DuplicateDatabaseConnectionNameException>(10353, "DATASOURCE-003")
        ExceptionResponseCodeRegistry.register<DatabaseConnectionProbeFailedException>(10354, "DATASOURCE-004")
    }

    /**
     * Bounded pool used by the Elasticsearch HTTP client.
     *
     * @return probe executor named `agentgo-datasource-probe-`
     */
    @Bean(name = ["databaseConnectionProbeExecutor"], destroyMethod = "shutdown")
    fun databaseConnectionProbeExecutor(): ExecutorService {
        val threadNumber = AtomicInteger()
        return ThreadPoolExecutor(
            2,
            4,
            30,
            TimeUnit.SECONDS,
            ArrayBlockingQueue(16),
            { runnable ->
                Thread(runnable, "agentgo-datasource-probe-${threadNumber.incrementAndGet()}").apply {
                    isDaemon = true
                }
            },
            ThreadPoolExecutor.AbortPolicy(),
        )
    }
}
