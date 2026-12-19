package com.agentgo.datasource.service.impl

import com.agentgo.commons.dto.http.request.BatchIds
import com.agentgo.datasource.DatabaseConnectionDefaults
import com.agentgo.datasource.client.DatabaseConnectionClientRegistry
import com.agentgo.datasource.client.DatabaseConnectionProbe
import com.agentgo.datasource.client.DatabaseConnectionTarget
import com.agentgo.datasource.entity.DatabaseConnectionEntity
import com.agentgo.datasource.exception.DatabaseConnectionNotFoundException
import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.datasource.exception.DuplicateDatabaseConnectionNameException
import com.agentgo.datasource.exception.InvalidDatabaseConnectionRequestException
import com.agentgo.datasource.mapper.DatabaseConnectionMapper
import com.agentgo.datasource.repository.DatabaseConnectionRepository
import com.agentgo.datasource.security.AuthenticatedUserIdResolver
import com.agentgo.datasource.service.DatabaseConnectionService
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionSettings
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseConnectionTestRequest
import com.agentgo.dto.datasource.DatabaseConnectionTestResponse
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import com.agentgo.dto.datasource.DatabaseType
import com.agentgo.events.annotation.RecordSystemEvent
import com.agentgo.events.domain.SystemEventDomains
import java.time.Instant
import java.util.concurrent.TimeUnit
import org.springframework.stereotype.Service
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.support.TransactionTemplate

/** Default [DatabaseConnectionService] backed by JPA and one client per engine. */
@Service
class DatabaseConnectionServiceImpl(
    private val databaseConnectionRepository: DatabaseConnectionRepository,
    private val databaseConnectionMapper: DatabaseConnectionMapper,
    private val authenticatedUserIdResolver: AuthenticatedUserIdResolver,
    private val databaseConnectionClientRegistry: DatabaseConnectionClientRegistry,
    transactionManager: PlatformTransactionManager,
) : DatabaseConnectionService {
    private val writeTransaction = TransactionTemplate(transactionManager)
    private val readTransaction = TransactionTemplate(transactionManager).apply {
        isReadOnly = true
    }

    @RecordSystemEvent(
        domain = SystemEventDomains.DATABASE_CONNECTIONS,
        name = "Database connection created",
        comment = "Created database connection #{#result.name} (#{#result.id})",
    )
    override fun create(request: DatabaseConnectionCreateRequest): DatabaseConnectionResponse {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        request.groupName = normalizeGroup(request.groupName)
        request.name = requireText(request.name, "name", NAME_MAX_LENGTH)
        request.description = normalizeDescription(request.description)
        request.enabled = request.enabled ?: true
        normalizeSettings(request)
        return write {
            if (
                databaseConnectionRepository.existsByGroupNameAndNameAndCreator(
                    request.groupName,
                    request.name,
                    ownerUserId,
                )
            ) {
                throw DuplicateDatabaseConnectionNameException()
            }
            val saved = databaseConnectionRepository.save(
                databaseConnectionMapper.toEntity(ownerUserId, request),
            )
            databaseConnectionRepository.flush()
            databaseConnectionMapper.toResponse(saved)
        }
    }

    override fun get(id: Long): DatabaseConnectionResponse {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        return read {
            val entity = databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
                ?: throw DatabaseConnectionNotFoundException()
            databaseConnectionMapper.toResponse(entity)
        }
    }

    override fun list(
        status: DatabaseConnectionStatus?,
        databaseType: DatabaseType?,
    ): List<DatabaseConnectionResponse> {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        return read {
            val entities = when {
                status != null && databaseType != null ->
                    databaseConnectionRepository
                        .findByOwnerUserIdAndDatabaseTypeAndStatusOrderByUpdatedAtDesc(
                            ownerUserId,
                            databaseType,
                            status,
                        )
                status != null ->
                    databaseConnectionRepository.findByOwnerUserIdAndStatusOrderByUpdatedAtDesc(
                        ownerUserId,
                        status,
                    )
                databaseType != null ->
                    databaseConnectionRepository.findByOwnerUserIdAndDatabaseTypeOrderByUpdatedAtDesc(
                        ownerUserId,
                        databaseType,
                    )
                else -> databaseConnectionRepository.findByOwnerUserIdOrderByUpdatedAtDesc(ownerUserId)
            }
            entities.map(databaseConnectionMapper::toResponse)
        }
    }

    @RecordSystemEvent(
        domain = SystemEventDomains.DATABASE_CONNECTIONS,
        name = "Database connection updated",
        comment = "Updated database connection #{#result.name} (#{#id})",
    )
    override fun update(id: Long, request: DatabaseConnectionUpdateRequest): DatabaseConnectionResponse {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        request.groupName = normalizeGroup(request.groupName)
        request.name = requireText(request.name, "name", NAME_MAX_LENGTH)
        request.description = normalizeDescription(request.description)
        request.enabled = request.enabled ?: true
        normalizeSettings(request)
        return write {
            val entity = databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
                ?: throw DatabaseConnectionNotFoundException()
            val creator = entity.creator?.takeIf { it.isNotBlank() } ?: ownerUserId
            if (
                databaseConnectionRepository.existsByGroupNameAndNameAndCreatorAndIdNot(
                    request.groupName,
                    request.name,
                    creator,
                    id,
                )
            ) {
                throw DuplicateDatabaseConnectionNameException()
            }
            val connectionChanged = connectionChanged(entity, request)
            databaseConnectionMapper.applyUpdate(entity, request)
            if (connectionChanged) {
                entity.status = DatabaseConnectionStatus.UNKNOWN
                entity.serverVersion = null
                entity.lastError = null
                entity.lastTestedAt = null
            }
            val saved = databaseConnectionRepository.save(entity)
            databaseConnectionRepository.flush()
            databaseConnectionMapper.toResponse(saved)
        }
    }

    @RecordSystemEvent(
        domain = SystemEventDomains.DATABASE_CONNECTIONS,
        name = "Database connection deleted",
        comment = "Deleted database connection #{#id}",
    )
    override fun delete(id: Long) {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        write {
            val entity = databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
                ?: throw DatabaseConnectionNotFoundException()
            databaseConnectionRepository.delete(entity)
        }
    }

    @RecordSystemEvent(
        domain = SystemEventDomains.DATABASE_CONNECTIONS,
        name = "Database connections deleted",
        comment = "Deleted #{#ids.size()} database connections",
    )
    override fun deleteAll(ids: List<Long>) {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        val distinct = BatchIds.requireDistinctOr(ids) { InvalidDatabaseConnectionRequestException(it) }
        write {
            val entities = distinct.map { id ->
                databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
                    ?: throw DatabaseConnectionNotFoundException()
            }
            entities.forEach(databaseConnectionRepository::delete)
        }
    }

    override fun test(id: Long): DatabaseConnectionResponse {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        val entity = read {
            databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
                ?: throw DatabaseConnectionNotFoundException()
        }
        return try {
            val probeResult = probe(toTarget(entity))
            recordSuccess(ownerUserId, id, probeResult)
        } catch (ex: DatabaseConnectionProbeFailedException) {
            recordFailure(ownerUserId, id, ex)
            throw ex
        }
    }

    override fun testDraft(request: DatabaseConnectionTestRequest): DatabaseConnectionTestResponse {
        val ownerUserId = authenticatedUserIdResolver.requireUserId()
        val stored = loadOwned(ownerUserId, request.id)
        if (stored != null && request.password.isNullOrBlank()) {
            request.password = stored.password
        }
        normalizeSettings(request)
        val started = System.nanoTime()
        return try {
            val probeResult = probe(toTarget(request))
            val persistedId = stored?.id
            if (stored != null && persistedId != null && matchesStored(stored, request)) {
                recordSuccess(ownerUserId, persistedId, probeResult)
            }
            DatabaseConnectionTestResponse(
                databaseType = checkNotNull(request.databaseType),
                serverVersion = probeResult.serverVersion?.take(VERSION_MAX_LENGTH),
                message = probeResult.message,
                elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started),
            )
        } catch (ex: DatabaseConnectionProbeFailedException) {
            val persistedId = stored?.id
            if (stored != null && persistedId != null && matchesStored(stored, request)) {
                recordFailure(ownerUserId, persistedId, ex)
            }
            throw ex
        }
    }

    private fun loadOwned(ownerUserId: String, id: Long?): DatabaseConnectionEntity? {
        if (id == null) {
            return null
        }
        if (id <= 0) {
            throw InvalidDatabaseConnectionRequestException("The database connection id must be positive.")
        }
        return read {
            databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
                ?: throw DatabaseConnectionNotFoundException()
        }
    }

    private fun probe(target: DatabaseConnectionTarget): DatabaseConnectionProbe =
        databaseConnectionClientRegistry.clientFor(target.databaseType).test(target)

    private fun recordSuccess(
        ownerUserId: String,
        id: Long,
        probeResult: DatabaseConnectionProbe,
    ): DatabaseConnectionResponse = write {
        val managed = databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
            ?: throw DatabaseConnectionNotFoundException()
        managed.status = DatabaseConnectionStatus.CONNECTED
        managed.serverVersion = probeResult.serverVersion?.take(VERSION_MAX_LENGTH)
        managed.lastTestedAt = Instant.now()
        managed.lastError = null
        val saved = databaseConnectionRepository.save(managed)
        databaseConnectionRepository.flush()
        databaseConnectionMapper.toResponse(saved)
    }

    private fun recordFailure(ownerUserId: String, id: Long, error: DatabaseConnectionProbeFailedException) {
        write {
            val managed = databaseConnectionRepository.findByIdAndOwnerUserId(id, ownerUserId)
                ?: throw DatabaseConnectionNotFoundException()
            managed.status = DatabaseConnectionStatus.ERROR
            managed.lastError = error.message.take(ERROR_MAX_LENGTH)
            databaseConnectionRepository.save(managed)
            databaseConnectionRepository.flush()
        }
    }

    private fun toTarget(entity: DatabaseConnectionEntity): DatabaseConnectionTarget =
        DatabaseConnectionTarget(
            databaseType = entity.databaseType,
            host = entity.host,
            port = entity.port,
            databaseName = entity.databaseName,
            username = entity.username,
            password = entity.password,
            useSsl = entity.useSsl,
            scheme = entity.scheme,
        )

    private fun toTarget(settings: DatabaseConnectionSettings): DatabaseConnectionTarget =
        DatabaseConnectionTarget(
            databaseType = checkNotNull(settings.databaseType),
            host = settings.host,
            port = checkNotNull(settings.port),
            databaseName = settings.databaseName,
            username = settings.username,
            password = settings.password,
            useSsl = settings.useSsl == true,
            scheme = settings.scheme ?: "http",
        )

    private fun connectionChanged(
        entity: DatabaseConnectionEntity,
        request: DatabaseConnectionUpdateRequest,
    ): Boolean =
        entity.databaseType != request.databaseType ||
            entity.host != request.host ||
            entity.port != request.port ||
            entity.databaseName != request.databaseName ||
            entity.username != request.username ||
            (request.password != null && request.password != entity.password) ||
            entity.useSsl != (request.useSsl == true) ||
            entity.scheme != (request.scheme ?: "http")

    private fun matchesStored(entity: DatabaseConnectionEntity, settings: DatabaseConnectionSettings): Boolean =
        entity.databaseType == settings.databaseType &&
            entity.host == settings.host &&
            entity.port == settings.port &&
            entity.databaseName == settings.databaseName &&
            entity.username == settings.username &&
            (settings.password == null || settings.password == entity.password) &&
            entity.useSsl == (settings.useSsl == true) &&
            entity.scheme == (settings.scheme ?: "http")

    private fun normalizeSettings(settings: DatabaseConnectionSettings) {
        val databaseType = settings.databaseType
            ?: throw InvalidDatabaseConnectionRequestException("databaseType is required.")
        settings.databaseType = databaseType
        settings.host = requireHost(settings.host)
        settings.port = normalizePort(settings.port, databaseType)
        settings.databaseName = normalizeDatabaseName(settings.databaseName, databaseType)
        settings.username = normalizeUsername(settings.username)
        settings.password = normalizePassword(settings.password)
        val useSsl = settings.useSsl == true
        settings.useSsl = useSsl
        settings.scheme = normalizeScheme(settings.scheme, databaseType, useSsl)
    }

    private fun normalizePort(port: Int?, databaseType: DatabaseType): Int {
        val resolved = port ?: DatabaseConnectionDefaults.port(databaseType)
        if (resolved !in 1..MAX_PORT) {
            throw InvalidDatabaseConnectionRequestException("port must be between 1 and 65535.")
        }
        return resolved
    }

    private fun normalizeScheme(scheme: String?, databaseType: DatabaseType, useSsl: Boolean): String {
        if (databaseType != DatabaseType.ELASTICSEARCH) {
            return "http"
        }
        if (useSsl) {
            return "https"
        }
        val resolved = scheme?.trim()?.lowercase().orEmpty().ifEmpty { "http" }
        if (resolved != "http" && resolved != "https") {
            throw InvalidDatabaseConnectionRequestException("scheme must be http or https.")
        }
        return resolved
    }

    private fun normalizeDatabaseName(value: String?, databaseType: DatabaseType): String? {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            if (DatabaseConnectionDefaults.requiresDatabaseName(databaseType)) {
                throw InvalidDatabaseConnectionRequestException(
                    "databaseName is required for ${databaseType.name}.",
                )
            }
            return null
        }
        if (trimmed.length > DATABASE_NAME_MAX_LENGTH || !DATABASE_NAME_PATTERN.matches(trimmed)) {
            throw InvalidDatabaseConnectionRequestException(
                "databaseName must be 1..63 characters and use letters, digits, and underscores.",
            )
        }
        return trimmed
    }

    private fun normalizeUsername(value: String?): String? {
        val trimmed = value?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return null
        }
        if (!USERNAME_PATTERN.matches(trimmed)) {
            throw InvalidDatabaseConnectionRequestException(
                "username must be 1..255 characters without spaces or slashes.",
            )
        }
        return trimmed
    }

    private fun normalizePassword(value: String?): String? {
        if (value.isNullOrBlank()) {
            return null
        }
        if (value.length > PASSWORD_MAX_LENGTH || value.any { it.isISOControl() }) {
            throw InvalidDatabaseConnectionRequestException(
                "password must be at most 4000 characters and must not contain control characters.",
            )
        }
        return value
    }

    private fun requireHost(value: String): String {
        val trimmed = requireText(value, "host", HOST_MAX_LENGTH)
        if (!HOST_PATTERN.matches(trimmed)) {
            throw InvalidDatabaseConnectionRequestException(
                "host must be a hostname or IPv4 address.",
            )
        }
        return trimmed
    }

    private fun normalizeGroup(value: String): String {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            return "default"
        }
        if (trimmed.length > NAME_MAX_LENGTH) {
            throw InvalidDatabaseConnectionRequestException(
                "groupName must be at most 255 characters.",
            )
        }
        return trimmed
    }

    private fun requireText(value: String, fieldName: String, maxLength: Int): String {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) {
            throw InvalidDatabaseConnectionRequestException(
                "The database connection $fieldName must not be blank.",
            )
        }
        if (trimmed.length > maxLength) {
            throw InvalidDatabaseConnectionRequestException(
                "The database connection $fieldName must be at most $maxLength characters.",
            )
        }
        return trimmed
    }

    private fun normalizeDescription(description: String?): String? {
        val trimmed = description?.trim().orEmpty()
        if (trimmed.isEmpty()) {
            return null
        }
        if (trimmed.length > DESCRIPTION_MAX_LENGTH) {
            throw InvalidDatabaseConnectionRequestException(
                "description must be at most 2000 characters.",
            )
        }
        return trimmed
    }

    private fun <T> read(action: () -> T): T =
        readTransaction.execute { action() } ?: error("Database connection read transaction returned null")

    private fun <T> write(action: () -> T): T =
        writeTransaction.execute { action() } ?: error("Database connection write transaction returned null")

    private companion object {
        const val NAME_MAX_LENGTH = 255
        const val HOST_MAX_LENGTH = 253
        const val DATABASE_NAME_MAX_LENGTH = 63
        const val PASSWORD_MAX_LENGTH = 4000
        const val DESCRIPTION_MAX_LENGTH = 2000
        const val VERSION_MAX_LENGTH = 255
        const val ERROR_MAX_LENGTH = 2000
        const val MAX_PORT = 65535
        val HOST_PATTERN = Regex(
            "^(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$",
        )
        val DATABASE_NAME_PATTERN = Regex("^[A-Za-z_][A-Za-z0-9_]*$")
        val USERNAME_PATTERN = Regex("^[^\\p{Cntrl}\\s/\\\\]{1,255}$")
    }
}
