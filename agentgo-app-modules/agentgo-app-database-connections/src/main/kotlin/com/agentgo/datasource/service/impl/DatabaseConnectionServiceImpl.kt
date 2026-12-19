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

