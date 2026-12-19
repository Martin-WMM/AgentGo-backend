package com.agentgo.datasource.service.impl

import com.agentgo.datasource.client.DatabaseConnectionClient
import com.agentgo.datasource.client.DatabaseConnectionClientRegistry
import com.agentgo.datasource.client.DatabaseConnectionProbe
import com.agentgo.datasource.client.DatabaseConnectionTarget
import com.agentgo.datasource.entity.DatabaseConnectionEntity
import com.agentgo.datasource.exception.DatabaseConnectionException
import com.agentgo.datasource.exception.DatabaseConnectionNotFoundException
import com.agentgo.datasource.exception.DatabaseConnectionProbeFailedException
import com.agentgo.datasource.exception.DuplicateDatabaseConnectionNameException
import com.agentgo.datasource.exception.InvalidDatabaseConnectionRequestException
import com.agentgo.datasource.mapper.DatabaseConnectionMapper
import com.agentgo.datasource.repository.DatabaseConnectionRepository
import com.agentgo.datasource.security.AuthenticatedUserIdResolver
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseConnectionTestRequest
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import com.agentgo.dto.datasource.DatabaseType
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import org.mockito.kotlin.any
import org.mockito.kotlin.argumentCaptor
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.doThrow
import org.mockito.kotlin.mock
import org.mockito.kotlin.never
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.transaction.PlatformTransactionManager
import org.springframework.transaction.TransactionDefinition
import org.springframework.transaction.TransactionStatus
import org.springframework.transaction.support.SimpleTransactionStatus

class DatabaseConnectionServiceImplTest {
    private val databaseConnectionRepository = mock<DatabaseConnectionRepository>()
    private val databaseConnectionMapper = mock<DatabaseConnectionMapper>()
    private val authenticatedUserIdResolver = mock<AuthenticatedUserIdResolver>()
    private val databaseConnectionClientRegistry = mock<DatabaseConnectionClientRegistry>()
    private val client = mock<DatabaseConnectionClient>()
    private val service = DatabaseConnectionServiceImpl(
        databaseConnectionRepository,
        databaseConnectionMapper,
        authenticatedUserIdResolver,
        databaseConnectionClientRegistry,
        PassThroughTransactionManager(),
    )

    @Test
    fun `creates a postgres connection and applies the default port`() {
        val request = createRequest(port = null)
        val entity = entity()
        val response = sampleResponse()
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.existsByGroupNameAndNameAndCreator("default", "analytics", "ada"))
            .thenReturn(false)
        whenever(databaseConnectionMapper.toEntity(any(), any())).thenReturn(entity)
        whenever(databaseConnectionRepository.save(any<DatabaseConnectionEntity>())).thenReturn(entity)
        whenever(databaseConnectionMapper.toResponse(entity)).thenReturn(response)

        assertEquals(response, service.create(request))

        assertEquals(5432, request.port)
        assertEquals("http", request.scheme)
        verify(databaseConnectionRepository).save(entity)
    }

    @Test
    fun `rejects a duplicate group and name for the same creator`() {
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.existsByGroupNameAndNameAndCreator("default", "analytics", "ada"))
            .thenReturn(true)

        assertFailsWith<DuplicateDatabaseConnectionNameException> {
            service.create(createRequest())
        }
        verify(databaseConnectionRepository, never()).save(any())
    }

    @Test
    fun `rejects create when the engine or database name is missing`() {
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")

        assertFailsWith<InvalidDatabaseConnectionRequestException> {
            service.create(createRequest().apply { databaseType = null })
        }
        assertFailsWith<InvalidDatabaseConnectionRequestException> {
            service.create(createRequest(databaseName = " "))
        }
        verify(databaseConnectionRepository, never()).save(any())
    }

    @Test
    fun `rejects invalid host port username and scheme`() {
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")

        assertFailsWith<InvalidDatabaseConnectionRequestException> {
            service.create(createRequest(host = "bad host"))
        }
        assertFailsWith<InvalidDatabaseConnectionRequestException> {
            service.create(createRequest(port = 0))
        }
        assertFailsWith<InvalidDatabaseConnectionRequestException> {
            service.create(createRequest().apply { username = "bad/name" })
        }
        assertFailsWith<InvalidDatabaseConnectionRequestException> {
            service.create(
                createRequest(databaseType = DatabaseType.ELASTICSEARCH, databaseName = null).apply {
                    scheme = "ftp"
                },
            )
        }
    }

    @Test
    fun `forces https for an elasticsearch connection that requests tls`() {
        val request = createRequest(databaseType = DatabaseType.ELASTICSEARCH, databaseName = null).apply {
            useSsl = true
            scheme = "http"
        }
        val entity = entity(databaseType = DatabaseType.ELASTICSEARCH)
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionMapper.toEntity(any(), any())).thenReturn(entity)
        whenever(databaseConnectionRepository.save(any<DatabaseConnectionEntity>())).thenReturn(entity)
        whenever(databaseConnectionMapper.toResponse(any())).thenReturn(sampleResponse(DatabaseType.ELASTICSEARCH))

        service.create(request)

        assertEquals("https", request.scheme)
        assertNull(request.databaseName)
    }

    @Test
    fun `returns one owned connection and lists by status and engine`() {
        val entity = entity()
        val response = sampleResponse()
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(entity)
        whenever(databaseConnectionRepository.findByOwnerUserIdOrderByUpdatedAtDesc("ada")).thenReturn(listOf(entity))
        whenever(
            databaseConnectionRepository.findByOwnerUserIdAndStatusOrderByUpdatedAtDesc(
                "ada",
                DatabaseConnectionStatus.CONNECTED,
            ),
        ).thenReturn(listOf(entity))
        whenever(
            databaseConnectionRepository.findByOwnerUserIdAndDatabaseTypeOrderByUpdatedAtDesc(
                "ada",
                DatabaseType.MYSQL,
            ),
        ).thenReturn(emptyList())
        whenever(
            databaseConnectionRepository.findByOwnerUserIdAndDatabaseTypeAndStatusOrderByUpdatedAtDesc(
                "ada",
                DatabaseType.POSTGRESQL,
                DatabaseConnectionStatus.UNKNOWN,
            ),
        ).thenReturn(listOf(entity))
        whenever(databaseConnectionMapper.toResponse(entity)).thenReturn(response)

        assertEquals(response, service.get(7L))
        assertEquals(listOf(response), service.list(null, null))
        assertEquals(listOf(response), service.list(DatabaseConnectionStatus.CONNECTED, null))
        assertEquals(emptyList(), service.list(null, DatabaseType.MYSQL))
        assertEquals(
            listOf(response),
            service.list(DatabaseConnectionStatus.UNKNOWN, DatabaseType.POSTGRESQL),
        )
    }

    @Test
    fun `get throws when the connection is not owned`() {
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(4L, "ada")).thenReturn(null)

        assertFailsWith<DatabaseConnectionNotFoundException> { service.get(4L) }
    }

    @Test
    fun `update keeps the saved password and resets status when the host changes`() {
        val entity = entity(status = DatabaseConnectionStatus.CONNECTED)
        val unchanged = updateRequest(password = " ")
        val moved = updateRequest(host = "other.example.com", password = "")
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(entity)
        whenever(databaseConnectionRepository.save(entity)).thenReturn(entity)
        whenever(databaseConnectionMapper.toResponse(entity)).thenReturn(sampleResponse())

        service.update(7L, unchanged)
        assertEquals(DatabaseConnectionStatus.CONNECTED, entity.status)

        service.update(7L, moved)
        assertEquals(DatabaseConnectionStatus.UNKNOWN, entity.status)
        assertNull(entity.serverVersion)
        assertNull(entity.lastTestedAt)
    }

    @Test
    fun `update rejects a duplicate name and a missing row`() {
        val entity = entity()
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(entity)
        whenever(
            databaseConnectionRepository.existsByGroupNameAndNameAndCreatorAndIdNot(
                "default",
                "analytics",
                "ada",
                7L,
            ),
        ).thenReturn(true)

        assertFailsWith<DuplicateDatabaseConnectionNameException> {
            service.update(7L, updateRequest())
        }
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(8L, "ada")).thenReturn(null)
        assertFailsWith<DatabaseConnectionNotFoundException> {
            service.update(8L, updateRequest())
        }
        verify(databaseConnectionRepository, never()).save(any())
    }

    @Test
    fun `deletes one connection and a batch of connections`() {
        val first = entity()
        val second = entity().apply { id = 8L }
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(first)
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(8L, "ada")).thenReturn(second)

        service.delete(7L)
        service.deleteAll(listOf(7L, 8L, 7L))

        verify(databaseConnectionRepository, org.mockito.kotlin.times(2)).delete(first)
        verify(databaseConnectionRepository).delete(second)
    }

    @Test
    fun `delete reports a missing connection and rejects an empty batch`() {
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(null)

        assertFailsWith<DatabaseConnectionNotFoundException> { service.delete(7L) }
        assertFailsWith<InvalidDatabaseConnectionRequestException> { service.deleteAll(emptyList()) }
        verify(databaseConnectionRepository, never()).delete(any<DatabaseConnectionEntity>())
    }

    @Test
    fun `test records a successful probe on the saved connection`() {
        val entity = entity()
        val response = sampleResponse(status = DatabaseConnectionStatus.CONNECTED)
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(entity)
        whenever(databaseConnectionClientRegistry.clientFor(DatabaseType.POSTGRESQL)).thenReturn(client)
        whenever(client.test(any())).thenReturn(DatabaseConnectionProbe("16.4", "PostgreSQL connection succeeded."))
        whenever(databaseConnectionRepository.save(entity)).thenReturn(entity)
        whenever(databaseConnectionMapper.toResponse(entity)).thenReturn(response)

        assertEquals(response, service.test(7L))

        assertEquals(DatabaseConnectionStatus.CONNECTED, entity.status)
        assertEquals("16.4", entity.serverVersion)
        assertNull(entity.lastError)
    }

    @Test
    fun `test stores the failure and still reports it to the caller`() {
        val entity = entity()
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(entity)
        whenever(databaseConnectionClientRegistry.clientFor(DatabaseType.POSTGRESQL)).thenReturn(client)
        whenever(client.test(any())).thenThrow(DatabaseConnectionProbeFailedException("PostgreSQL connection failed."))
        whenever(databaseConnectionRepository.save(entity)).thenReturn(entity)

        val error = assertFailsWith<DatabaseConnectionProbeFailedException> { service.test(7L) }

        assertEquals("PostgreSQL connection failed.", error.message)
        assertEquals(DatabaseConnectionStatus.ERROR, entity.status)
        assertEquals("PostgreSQL connection failed.", entity.lastError)
    }

    @Test
    fun `draft test borrows the stored password when the form matches the saved row`() {
        val entity = entity(password = "s3cret-password")
        val request = testRequest(password = null, id = 7L)
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(entity)
        whenever(databaseConnectionClientRegistry.clientFor(DatabaseType.POSTGRESQL)).thenReturn(client)
        whenever(client.test(any())).thenReturn(DatabaseConnectionProbe("16.4", "PostgreSQL connection succeeded."))
        whenever(databaseConnectionRepository.save(entity)).thenReturn(entity)
        whenever(databaseConnectionMapper.toResponse(entity)).thenReturn(sampleResponse())

        val tested = service.testDraft(request)

        val target = argumentCaptor<DatabaseConnectionTarget>()
        verify(client).test(target.capture())
        assertEquals("s3cret-password", target.firstValue.password)
        assertEquals("16.4", tested.serverVersion)
        assertEquals(DatabaseConnectionStatus.CONNECTED, entity.status)
    }

    @Test
    fun `draft test does not update a saved row when the host differs`() {
        val entity = entity()
        whenever(authenticatedUserIdResolver.requireUserId()).thenReturn("ada")
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(7L, "ada")).thenReturn(entity)
        whenever(databaseConnectionClientRegistry.clientFor(DatabaseType.POSTGRESQL)).thenReturn(client)
        whenever(client.test(any())).thenReturn(DatabaseConnectionProbe("16.4", "ok"))

        service.testDraft(testRequest(host = "other.example.com", id = 7L))

        verify(databaseConnectionRepository, never()).save(any())
        assertEquals(DatabaseConnectionStatus.UNKNOWN, entity.status)
    }

    @Test
    fun `draft test requires authentication and a positive saved id`() {
        doThrow(
            DatabaseConnectionException(
                1002,
                "AUTH-002",
                org.springframework.http.HttpStatus.UNAUTHORIZED,
                "Authentication is required.",
            ),
        ).whenever(authenticatedUserIdResolver).requireUserId()

        assertFailsWith<DatabaseConnectionException> { service.testDraft(testRequest()) }

        doReturn("ada").whenever(authenticatedUserIdResolver).requireUserId()
        assertFailsWith<InvalidDatabaseConnectionRequestException> {
            service.testDraft(testRequest(id = 0))
        }
        whenever(databaseConnectionRepository.findByIdAndOwnerUserId(9L, "ada")).thenReturn(null)
        assertFailsWith<DatabaseConnectionNotFoundException> {
            service.testDraft(testRequest(id = 9L))
        }
    }

    private fun createRequest(
        host: String = "db.example.com",
        databaseType: DatabaseType = DatabaseType.POSTGRESQL,
        databaseName: String? = "analytics",
        port: Int? = 5432,
    ) = DatabaseConnectionCreateRequest().apply {
        groupName = ""
        name = "analytics"
        this.databaseType = databaseType
        this.host = host
        this.port = port
        this.databaseName = databaseName
        username = "agentgo"
        password = "secret"
        description = "warehouse"
    }

    private fun updateRequest(
        host: String = "db.example.com",
        password: String? = null,
    ) = DatabaseConnectionUpdateRequest().apply {
        name = "analytics"
        databaseType = DatabaseType.POSTGRESQL
        this.host = host
        port = 5432
        databaseName = "analytics"
        username = "agentgo"
        this.password = password
    }

    private fun testRequest(
        host: String = "db.example.com",
        password: String? = "secret",
        id: Long? = null,
    ) = DatabaseConnectionTestRequest().apply {
        this.id = id
        databaseType = DatabaseType.POSTGRESQL
        this.host = host
        port = 5432
        databaseName = "analytics"
        username = "agentgo"
        this.password = password
    }

    private fun entity(
        host: String = "db.example.com",
        status: DatabaseConnectionStatus = DatabaseConnectionStatus.UNKNOWN,
        password: String? = "secret",
        databaseType: DatabaseType = DatabaseType.POSTGRESQL,
    ) = DatabaseConnectionEntity(
        id = 7L,
        ownerUserId = "ada",
        groupName = "default",
        name = "analytics",
        databaseType = databaseType,
        host = host,
        port = 5432,
        databaseName = "analytics",
        username = "agentgo",
        password = password,
        scheme = "http",
        status = status,
        creator = "ada",
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-01-02T00:00:00Z"),
    )

    private fun sampleResponse(
        databaseType: DatabaseType = DatabaseType.POSTGRESQL,
        status: DatabaseConnectionStatus = DatabaseConnectionStatus.UNKNOWN,
    ) = DatabaseConnectionResponse(
        id = 7L,
        groupName = "default",
        name = "analytics",
        databaseType = databaseType,
        host = "db.example.com",
        port = 5432,
        databaseName = "analytics",
        username = "agentgo",
        passwordConfigured = true,
        useSsl = false,
        scheme = "http",
        enabled = true,
        status = status,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-01-02T00:00:00Z"),
    )

    private class PassThroughTransactionManager : PlatformTransactionManager {
        override fun getTransaction(definition: TransactionDefinition?): TransactionStatus =
            SimpleTransactionStatus()

        override fun commit(status: TransactionStatus) = Unit

        override fun rollback(status: TransactionStatus) = Unit
    }
}
