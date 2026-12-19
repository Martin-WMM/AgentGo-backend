package com.agentgo.datasource.controller

import com.agentgo.commons.dto.http.request.BatchIdsRequest
import com.agentgo.commons.dto.http.response.status.success.DatasourceResponseCodeRegistry
import com.agentgo.datasource.service.DatabaseConnectionService
import com.agentgo.dto.datasource.DatabaseConnectionCreateRequest
import com.agentgo.dto.datasource.DatabaseConnectionResponse
import com.agentgo.dto.datasource.DatabaseConnectionStatus
import com.agentgo.dto.datasource.DatabaseConnectionTestRequest
import com.agentgo.dto.datasource.DatabaseConnectionTestResponse
import com.agentgo.dto.datasource.DatabaseConnectionUpdateRequest
import com.agentgo.dto.datasource.DatabaseType
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.mockito.kotlin.mock
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.http.HttpStatus

class DatabaseConnectionControllerTest {
    private val databaseConnectionService = mock<DatabaseConnectionService>()
    private val controller = DatabaseConnectionController(databaseConnectionService)

    @Test
    fun `delegates crud and test operations and wraps success codes`() {
        val id = 7L
        val createRequest = DatabaseConnectionCreateRequest().apply { name = "analytics" }
        val updateRequest = DatabaseConnectionUpdateRequest().apply { name = "analytics" }
        val draft = DatabaseConnectionTestRequest().apply { host = "db.example.com" }
        val response = sampleResponse()
        val tested = DatabaseConnectionTestResponse(
            databaseType = DatabaseType.POSTGRESQL,
            serverVersion = "16.4",
            message = "PostgreSQL connection succeeded.",
            elapsedMillis = 12,
        )
        whenever(databaseConnectionService.create(createRequest)).thenReturn(response)
        whenever(databaseConnectionService.get(id)).thenReturn(response)
        whenever(databaseConnectionService.list(DatabaseConnectionStatus.CONNECTED, DatabaseType.POSTGRESQL))
            .thenReturn(listOf(response))
        whenever(databaseConnectionService.update(id, updateRequest)).thenReturn(response)
        whenever(databaseConnectionService.test(id)).thenReturn(response)
        whenever(databaseConnectionService.testDraft(draft)).thenReturn(tested)

        assertEquals(DatasourceResponseCodeRegistry.CREATED, controller.create(createRequest).code)
        assertEquals(DatasourceResponseCodeRegistry.RETRIEVED, controller.get(id).code)
        assertEquals(
            DatasourceResponseCodeRegistry.LIST_RETRIEVED,
            controller.list(DatabaseConnectionStatus.CONNECTED, DatabaseType.POSTGRESQL).code,
        )
        assertEquals(DatasourceResponseCodeRegistry.UPDATED, controller.update(id, updateRequest).code)
        assertEquals(DatasourceResponseCodeRegistry.TESTED, controller.test(id).code)
        assertEquals(tested, controller.testDraft(draft).data)
        val deleted = controller.delete(id)
        assertEquals(HttpStatus.NO_CONTENT, deleted.statusCode)
        assertNull(deleted.body)
        verify(databaseConnectionService).delete(id)
    }

    @Test
    fun `deleteAll returns no content and delegates ids`() {
        val request = BatchIdsRequest().apply { ids = listOf(4L, 5L) }

        val deleted = controller.deleteAll(request)

        assertEquals(HttpStatus.NO_CONTENT, deleted.statusCode)
        verify(databaseConnectionService).deleteAll(listOf(4L, 5L))
    }

    private fun sampleResponse() = DatabaseConnectionResponse(
        id = 7L,
        groupName = "default",
        name = "analytics",
        databaseType = DatabaseType.POSTGRESQL,
        host = "db.example.com",
        port = 5432,
        passwordConfigured = true,
        useSsl = false,
        scheme = "http",
        enabled = true,
        status = DatabaseConnectionStatus.UNKNOWN,
        createdAt = Instant.parse("2026-01-01T00:00:00Z"),
        updatedAt = Instant.parse("2026-01-02T00:00:00Z"),
    )
}
